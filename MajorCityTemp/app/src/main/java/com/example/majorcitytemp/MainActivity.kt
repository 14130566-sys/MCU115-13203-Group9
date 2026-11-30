package com.example.majorcitytemp

import android.content.Context
import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.Spinner
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.gson.Gson
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException

class MainActivity : AppCompatActivity() {

    data class WeatherResponse(val main: MainData, val name: String)
    data class MainData(val temp: Double, val humidity: Int)

    private val cityList = listOf(
        "Taipei",
        "New Taipei",
        "Taoyuan",
        "Hsinchu",
        "Miaoli",
        "Taichung",
        "Changhua",
        "Nantou",
        "Yunlin",
        "Chiayi",
        "Tainan",
        "Kaohsiung",
        "Pingtung",
        "Yilan",
        "Hualien",
        "Taitung",
        "Keelung",
        "Penghu",
        "Kinmen",
        "Lianjiang"
    )

    private lateinit var citySpinner: Spinner

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        citySpinner = findViewById(R.id.citySpinner)
        val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, cityList)
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        citySpinner.adapter = adapter

        val btnGetTemp = findViewById<Button>(R.id.btnGetTemp)

        btnGetTemp.setOnClickListener {
            val selectedCity = citySpinner.selectedItem.toString()
            checkApiKeyAndFetch(selectedCity)
        }

        btnGetTemp.setOnLongClickListener {
            showApiKeyDialog(true)
            true
        }
    }

    private fun getSavedApiKey(): String {
        val prefs = getSharedPreferences("weather_prefs", MODE_PRIVATE)
        return prefs.getString("api_key", "Your API Key Here") ?: "Your API Key Here"
    }

    private fun saveApiKey(apiKey: String) {
        val prefs = getSharedPreferences("weather_prefs", MODE_PRIVATE)
        prefs.edit().putString("api_key", apiKey).apply()
    }

    private fun checkApiKeyAndFetch(city: String) {
        val apiKey = getSavedApiKey()
        if (apiKey.isBlank() || apiKey == "Your API Key Here") {
            showApiKeyDialog(false)
        } else {
            fetchWeather(apiKey, city)
        }
    }

    private fun showApiKeyDialog(isUpdating: Boolean) {
        val input = EditText(this).apply {
            hint = "Enter OpenWeatherMap API Key"
            val currentKey = getSavedApiKey()
            if (currentKey != "Your API Key Here") {
                setText(currentKey)
            }
        }

        AlertDialog.Builder(this)
            .setTitle(if (isUpdating) "Update API Key" else "API Key Required")
            .setMessage("Please enter your OpenWeatherMap API key:")
            .setView(input)
            .setPositiveButton("Save") { dialog, _ ->
                val key = input.text.toString().trim()
                if (key.isNotEmpty()) {
                    saveApiKey(key)
                    if (!isUpdating) {
                        val selectedCity = citySpinner.selectedItem.toString()
                        fetchWeather(key, selectedCity)
                    }
                }
                dialog.dismiss()
            }
            .setNegativeButton("Cancel") { dialog, _ ->
                dialog.dismiss()
            }
            .create()
            .show()
    }

    private fun fetchWeather(apiKey: String, city: String) {
        val url = "https://api.openweathermap.org/data/2.5/weather?q=$city,TW&units=metric&appid=$apiKey"

        val client = OkHttpClient()

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val request = Request.Builder()
                    .url(url)
                    .build()

                val response = client.newCall(request).execute()

                if (response.isSuccessful) {
                    val responseData = response.body?.string()

                    if (responseData != null) {
                        val gson = Gson()
                        val weatherData = gson.fromJson(responseData, WeatherResponse::class.java)

                        withContext(Dispatchers.Main) {
                            showAlertDialog(
                                "Current Weather",
                                "City: ${weatherData.name}\n" +
                                        "Temperature: ${weatherData.main.temp}°C\n" +
                                        "Humidity: ${weatherData.main.humidity}%"
                            )
                        }
                    }
                } else {
                    withContext(Dispatchers.Main) {
                        showAlertDialog("Error", "Failed to get data. Code: ${response.code}\nPlease check if your API key is valid.")
                    }
                }
            } catch (e: IOException) {
                e.printStackTrace()
                withContext(Dispatchers.Main) {
                    showAlertDialog("Error", "Network error: ${e.message}")
                }
            }
        }
    }

    private fun showAlertDialog(title: String, message: String) {
        AlertDialog.Builder(this)
            .setTitle(title)
            .setMessage(message)
            .setPositiveButton("OK") { dialog, _ ->
                dialog.dismiss()
            }
            .create()
            .show()
    }
}
