package epicarchitect.breakbadhabits.export

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import platform.Foundation.NSData
import platform.Foundation.NSFileManager
import platform.Foundation.NSFileSize
import platform.Foundation.NSNumber
import platform.Foundation.NSURL
import platform.Foundation.dataWithContentsOfFile
import platform.UIKit.UIDocumentPickerDelegateProtocol
import platform.UIKit.UIDocumentPickerViewController
import platform.UniformTypeIdentifiers.UTTypeJSON
import platform.darwin.NSObject
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue
import platform.posix.memcpy

@OptIn(ExperimentalForeignApi::class)
internal class IosBackupImporter {
    private var delegate: DocumentPickerDelegate? = null

    fun importData(onResult: (BackupResult) -> Unit) {
        val rootViewController = topPresentingViewController()
        if (rootViewController == null) {
            onResult(BackupResult.Failed(BackupFailure.Error))
            return
        }

        val picker = UIDocumentPickerViewController(
            forOpeningContentTypes = listOf(UTTypeJSON),
            asCopy = true,
        )
        val pickerDelegate = DocumentPickerDelegate(onResult)
        delegate = pickerDelegate
        picker.delegate = pickerDelegate
        rootViewController.presentViewController(picker, animated = true, completion = null)
    }
}

@OptIn(ExperimentalForeignApi::class)
private class DocumentPickerDelegate(private val onResult: (BackupResult) -> Unit) :
    NSObject(),
    UIDocumentPickerDelegateProtocol {

    override fun documentPicker(
        controller: UIDocumentPickerViewController,
        didPickDocumentsAtURLs: List<*>,
    ) {
        val url = didPickDocumentsAtURLs.firstOrNull() as? NSURL ?: return onResult(
            BackupResult.Failed(BackupFailure.InvalidFile),
        )
        processPickedUrl(url = url, onResult = onResult)
    }

    private fun processPickedUrl(
        url: NSURL,
        onResult: (BackupResult) -> Unit,
    ) {
        val path = url.path
            ?: return onResult(BackupResult.Failed(BackupFailure.InvalidFile))
        val fileName = url.lastPathComponent ?: path.substringAfterLast('/')
        val data = readPickedBackupData(url = url, path = path)
        if (data == null) {
            onResult(BackupResult.Failed(BackupFailure.InvalidFile))
        } else {
            CoroutineScope(Dispatchers.Default).launch {
                val result = try {
                    decodeBackup(
                        text = data.decodeToString(),
                        fileName = fileName,
                    )
                } catch (cancellation: CancellationException) {
                    throw cancellation
                } catch (_: Exception) {
                    BackupResult.Failed(BackupFailure.Error)
                }
                dispatch_async(dispatch_get_main_queue()) {
                    onResult(result)
                }
            }
        }
    }

    private fun readPickedBackupData(
        url: NSURL,
        path: String,
    ): ByteArray? {
        url.startAccessingSecurityScopedResource()
        return try {
            val fileSize = fileSize(path)
            if (fileSize == null || fileSize > MaxBackupBytes.toLong()) {
                null
            } else {
                readData(path)?.takeIf { it.size <= MaxBackupBytes }
            }
        } catch (_: Exception) {
            null
        } finally {
            url.stopAccessingSecurityScopedResource()
        }
    }

    override fun documentPickerWasCancelled(controller: UIDocumentPickerViewController) = Unit

    @OptIn(ExperimentalForeignApi::class)
    private fun readData(path: String): ByteArray? {
        val data = NSData.dataWithContentsOfFile(path) ?: return null
        val length = data.length.toInt()
        return when {
            length == 0 -> ByteArray(0)

            length > MaxBackupBytes -> null

            else -> {
                val bytes = ByteArray(length)
                bytes.usePinned { pinned ->
                    memcpy(pinned.addressOf(0), data.bytes, data.length)
                }
                bytes
            }
        }
    }
}

@OptIn(ExperimentalForeignApi::class)
private fun fileSize(path: String): Long? {
    val attributes = NSFileManager.defaultManager.attributesOfItemAtPath(path, error = null)
    return (attributes?.get(NSFileSize) as? NSNumber)?.longLongValue
}
