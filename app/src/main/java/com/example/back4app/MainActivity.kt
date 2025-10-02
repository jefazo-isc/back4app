package com.example.back4app

import android.media.MediaPlayer
import android.os.Bundle
import android.util.Log
import android.view.View
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.ImageView
import android.widget.Spinner
import android.widget.TextView
import android.widget.VideoView
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.bumptech.glide.Glide
import com.parse.ParseFile
import com.parse.ParseObject
import com.parse.ParseQuery
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.io.UnsupportedEncodingException
import java.net.URLEncoder

class MainActivity : AppCompatActivity() {

    private lateinit var spinner: Spinner
    private lateinit var imageView: ImageView
    private lateinit var videoView: VideoView
    private lateinit var textView: TextView
    private lateinit var statusTextView: TextView
    private lateinit var pdfWebView: WebView

    private var mediaPlayer: MediaPlayer? = null
    private val httpClient = OkHttpClient()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        spinner = findViewById(R.id.spinner)
        imageView = findViewById(R.id.imageView)
        videoView = findViewById(R.id.videoView)
        textView = findViewById(R.id.textView)
        statusTextView = findViewById(R.id.statusTextView)
        pdfWebView = findViewById(R.id.pdfWebView)

        val items = arrayOf("Selecciona un tipo", "image", "audio", "video", "text", "pdf")
        val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, items)
        spinner.adapter = adapter

        spinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                val selectedType = parent?.getItemAtPosition(position).toString()
                if (selectedType != "Selecciona un tipo") {
                    loadMedia(selectedType)
                }
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }
    }

    private fun loadMedia(type: String) {
        hideAllMediaViews()
        statusTextView.text = "Cargando $type..."
        statusTextView.visibility = View.VISIBLE

        val query = ParseQuery.getQuery<ParseObject>("Media")
        query.whereEqualTo("type", type)
        query.getFirstInBackground { parseObject, e ->
            if (e == null && parseObject != null) {
                val file: ParseFile? = parseObject.getParseFile("file")
                val title: String? = parseObject.getString("title")

                when (type) {
                    "image" -> {
                        file?.let {
                            statusTextView.text = title ?: "Imagen"
                            imageView.visibility = View.VISIBLE
                            Glide.with(this@MainActivity).load(it.url).into(imageView)
                        }
                    }
                    "audio" -> {
                        file?.let {
                            statusTextView.text = "Reproduciendo: ${title ?: ""}"
                            playAudio(it.url)
                        }
                    }
                    "video" -> {
                        file?.let {
                            statusTextView.text = "Viendo: ${title ?: ""}"
                            val mediaController = android.widget.MediaController(this)
                            mediaController.setAnchorView(videoView)
                            videoView.setMediaController(mediaController)
                            // **CORRECCIÓN FINAL: Usar setVideoPath con el String de la URL**
                            videoView.setVideoPath(file.url)
                            videoView.visibility = View.VISIBLE
                            videoView.requestFocus()
                            videoView.start()
                        }
                    }
                    "text" -> {
                        statusTextView.text = title ?: "Texto"
                        textView.visibility = View.VISIBLE
                        file?.let {
                            loadTextFromUrl(it.url)
                        } ?: run {
                            textView.text = "No se encontró un archivo de texto."
                        }
                    }
                    "pdf" -> {
                        file?.let {
                            statusTextView.text = "PDF listo: ${title ?: ""}"
                            pdfWebView.visibility = View.VISIBLE
                            showPdfInWebView(it.url)
                        }
                    }
                }
            } else {
                statusTextView.text = "Error al cargar: ${e?.message}"
                Log.e("ParseError", "Error fetching media", e)
            }
        }
    }

    private fun loadTextFromUrl(url: String) {
        textView.text = "Descargando contenido..."
        lifecycleScope.launch(Dispatchers.IO) {
            try {
                val request = Request.Builder().url(url).build()
                val response = httpClient.newCall(request).execute()
                val textContent = response.body?.string() ?: "El archivo está vacío."
                withContext(Dispatchers.Main) {
                    textView.text = textContent
                }
            } catch (e: IOException) {
                Log.e("TextDownloadError", "Failed to download text", e)
                withContext(Dispatchers.Main) {
                    textView.text = "Error al descargar el archivo de texto."
                }
            }
        }
    }

    private fun showPdfInWebView(pdfUrl: String) {
        try {
            val encodedUrl = URLEncoder.encode(pdfUrl, "UTF-8")
            val finalUrl = "https://docs.google.com/gview?embedded=true&url=$encodedUrl"
            pdfWebView.webViewClient = WebViewClient()
            pdfWebView.settings.javaScriptEnabled = true
            pdfWebView.loadUrl(finalUrl)
        } catch (ex: UnsupportedEncodingException) {
            statusTextView.text = "Error de codificación de URL."
            Log.e("PDFError", "URL Encoding failed", ex)
        }
    }

    private fun playAudio(url: String) {
        mediaPlayer?.release()
        mediaPlayer = MediaPlayer().apply {
            try {
                // **CORRECCIÓN FINAL: Usar setDataSource con el String de la URL**
                setDataSource(url)
                prepareAsync()
                setOnPreparedListener { it.start() }
                setOnErrorListener { _, _, _ ->
                    statusTextView.text = "Error al reproducir audio."
                    true
                }
            } catch (e: Exception) {
                statusTextView.text = "Error al preparar audio."
                Log.e("AudioError", "Could not prepare audio", e)
            }
        }
    }

    private fun hideAllMediaViews() {
        imageView.visibility = View.GONE
        videoView.visibility = View.GONE
        textView.visibility = View.GONE
        pdfWebView.visibility = View.GONE
        statusTextView.visibility = View.GONE

        if (videoView.isPlaying) {
            videoView.stopPlayback()
        }
        if (mediaPlayer?.isPlaying == true) {
            mediaPlayer?.stop()
            mediaPlayer?.release()
            mediaPlayer = null
        }
    }

    override fun onStop() {
        super.onStop()
        hideAllMediaViews()
    }
}

