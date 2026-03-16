package com.example.myapplication

import android.os.Bundle
import android.util.Log
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.core.graphics.toColorInt

import okhttp3.*
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody

import org.json.JSONObject
import java.io.IOException

class MainActivity : AppCompatActivity() {

    private val client = OkHttpClient()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val inputText = findViewById<EditText>(R.id.inputText)
        val btnSubmit = findViewById<Button>(R.id.btnSubmit)
        val emoji = findViewById<TextView>(R.id.emoji)
        val layout = findViewById<LinearLayout>(R.id.mainLayout)

        btnSubmit.setOnClickListener {

            val text = inputText.text.toString()

            if (text.isBlank()) {
                Toast.makeText(this, "Enter a sentence", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            analyzeSentiment(text, emoji, layout)
        }
    }

    private fun analyzeSentiment(text: String, emoji: TextView, layout: LinearLayout) {

        val API_KEY = BuildConfig.GEMINI_API_KEY

        val json = """
        {
          "contents": [{
            "parts":[{"text": "Respond ONLY with Positive or Negative. Sentence: $text"}]
          }]
        }
        """

        val body = json.toRequestBody("application/json".toMediaType())

        val request = Request.Builder()
            .url("https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent?key=$API_KEY")
            .post(body)
            .build()

        client.newCall(request).enqueue(object : Callback {

            override fun onFailure(call: Call, e: IOException) {

                Log.e("API_ERROR", e.toString())

                runOnUiThread {
                    Toast.makeText(this@MainActivity, "API call failed", Toast.LENGTH_LONG).show()
                }
            }

            override fun onResponse(call: Call, response: Response) {

                val res = response.body?.string()

                if (res == null) {
                    runOnUiThread {
                        Toast.makeText(this@MainActivity, "Empty response", Toast.LENGTH_LONG).show()
                    }
                    return
                }

                // ⭐ QUAN TRỌNG: In toàn bộ response ra Logcat
                Log.d("AI_RESPONSE", res)

                try {

                    val jsonObject = JSONObject(res)

                    if (jsonObject.has("error")) {
                        runOnUiThread {
                            Toast.makeText(this@MainActivity, "API error", Toast.LENGTH_LONG).show()
                        }
                        return
                    }

                    val textResponse =
                        jsonObject.getJSONArray("candidates")
                            .getJSONObject(0)
                            .getJSONObject("content")
                            .getJSONArray("parts")
                            .getJSONObject(0)
                            .getString("text")
                            .lowercase()

                    runOnUiThread {

                        if (textResponse.contains("positive")) {

                            emoji.text = "😀"
                            layout.setBackgroundColor("#00C853".toColorInt())

                        } else {

                            emoji.text = "☹️"
                            layout.setBackgroundColor("#8B0000".toColorInt())

                        }
                    }

                } catch (e: Exception) {

                    Log.e("PARSE_ERROR", e.toString())

                    runOnUiThread {
                        Toast.makeText(this@MainActivity, "Error parsing response", Toast.LENGTH_LONG).show()
                    }
                }
            }
        })
    }
}