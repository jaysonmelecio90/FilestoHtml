package com.filestohtml

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import com.filestohtml.databinding.ActivityMainBinding
import java.io.File

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding

    /** The most recent successful conversion, kept for the Save/Share actions. */
    private var lastResult: FileToHtmlConverter.Result? = null

    private val pickFile = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri -> uri?.let { convert(it) } }

    private val createDocument = registerForActivityResult(
        ActivityResultContracts.CreateDocument("text/html")
    ) { uri -> uri?.let { writeHtmlTo(it) } }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.pickButton.setOnClickListener { pickFile.launch(arrayOf("*/*")) }
        binding.saveButton.setOnClickListener {
            lastResult?.let { createDocument.launch(it.suggestedName) }
        }
        binding.shareButton.setOnClickListener { shareHtml() }

        // Handle a file shared/opened from another app.
        handleIncomingIntent(intent)
    }

    private fun handleIncomingIntent(intent: Intent?) {
        val uri: Uri? = when (intent?.action) {
            Intent.ACTION_SEND -> intent.getParcelableExtra(Intent.EXTRA_STREAM)
            Intent.ACTION_VIEW -> intent.data
            else -> null
        }
        uri?.let { convert(it) }
    }

    private fun convert(uri: Uri) {
        binding.statusText.text = getString(R.string.converting)
        try {
            val bytes = contentResolver.openInputStream(uri)?.use { it.readBytes() }
                ?: throw IllegalStateException("Could not open file")
            val name = queryDisplayName(uri) ?: "file"
            val mime = contentResolver.getType(uri)

            val result = FileToHtmlConverter.convert(bytes, name, mime)
            lastResult = result

            binding.statusText.text = "$name  →  ${result.suggestedName}  (${result.html.length} chars)"
            binding.previewText.text = result.html.take(4000)
            binding.saveButton.isEnabled = true
            binding.shareButton.isEnabled = true
        } catch (e: Exception) {
            lastResult = null
            binding.saveButton.isEnabled = false
            binding.shareButton.isEnabled = false
            binding.statusText.text = getString(R.string.conversion_failed, e.message ?: "unknown error")
        }
    }

    private fun writeHtmlTo(uri: Uri) {
        val html = lastResult?.html ?: return
        try {
            contentResolver.openOutputStream(uri)?.use { it.write(html.toByteArray(Charsets.UTF_8)) }
            Toast.makeText(this, getString(R.string.saved_to, uri.lastPathSegment ?: uri.toString()),
                Toast.LENGTH_LONG).show()
        } catch (e: Exception) {
            Toast.makeText(this, e.message ?: "Write failed", Toast.LENGTH_LONG).show()
        }
    }

    /** Writes the HTML to a cache file and launches a share sheet via FileProvider-free temp URI. */
    private fun shareHtml() {
        val result = lastResult ?: return
        try {
            val outDir = File(cacheDir, "shared").apply { mkdirs() }
            val file = File(outDir, result.suggestedName)
            file.writeText(result.html, Charsets.UTF_8)

            val uri = androidx.core.content.FileProvider.getUriForFile(
                this, "$packageName.fileprovider", file
            )
            val share = Intent(Intent.ACTION_SEND).apply {
                type = "text/html"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            startActivity(Intent.createChooser(share, getString(R.string.share_html)))
        } catch (e: Exception) {
            Toast.makeText(this, e.message ?: "Share failed", Toast.LENGTH_LONG).show()
        }
    }

    private fun queryDisplayName(uri: Uri): String? {
        contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) {
                val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) return c.getString(idx)
            }
        }
        return uri.lastPathSegment
    }
}
