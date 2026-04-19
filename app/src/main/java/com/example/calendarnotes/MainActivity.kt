package com.example.calendarnotes

import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.calendarnotes.data.AppDatabase
import com.example.calendarnotes.data.Note
import com.example.calendarnotes.databinding.ActivityMainBinding
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var db: AppDatabase

    private var selectedDate: String = ""
    private var currentNote: Note? = null

    private val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
    private val displayFormat = SimpleDateFormat("dd.MM.yyyy", Locale.getDefault())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        db = AppDatabase.getDatabase(this)

        val todayCalendar = Calendar.getInstance()
        selectedDate = dateFormat.format(todayCalendar.time)
        updateSelectedDateInfo(todayCalendar)
        loadNoteForDate(selectedDate)
        showHolidayDialog(todayCalendar)

        binding.calendarView.setOnDateChangeListener { _, year, month, dayOfMonth ->
            val calendar = Calendar.getInstance()
            calendar.set(year, month, dayOfMonth)

            selectedDate = dateFormat.format(calendar.time)
            updateSelectedDateInfo(calendar)
            loadNoteForDate(selectedDate)
        }

        binding.btnSave.setOnClickListener {
            saveNote()
        }

        binding.btnDelete.setOnClickListener {
            deleteNote()
        }
    }

    private fun updateSelectedDateInfo(calendar: Calendar) {
        binding.tvSelectedDate.text = "Выбранная дата: ${displayFormat.format(calendar.time)}"

        val holiday = HolidayProvider.getHoliday(calendar)
        binding.tvHoliday.text = if (holiday.isNotEmpty()) {
            "Праздник: $holiday"
        } else {
            "Праздник: нет"
        }
    }

    private fun loadNoteForDate(date: String) {
        lifecycleScope.launch {
            currentNote = db.noteDao().getNoteByDate(date)

            if (currentNote != null) {
                binding.tvSavedNote.text = "Сохраненная заметка:\n${currentNote!!.text}"
                binding.etNote.setText(currentNote!!.text)
            } else {
                binding.tvSavedNote.text = "На эту дату заметки нет"
                binding.etNote.setText("")
            }
        }
    }

    private fun saveNote() {
        val text = binding.etNote.text.toString().trim()

        if (text.isEmpty()) {
            Toast.makeText(this, "Введите текст заметки", Toast.LENGTH_SHORT).show()
            return
        }

        lifecycleScope.launch {
            val existing = db.noteDao().getNoteByDate(selectedDate)

            if (existing == null) {
                val note = Note(
                    date = selectedDate,
                    text = text
                )
                db.noteDao().insert(note)
            } else {
                val updatedNote = existing.copy(
                    text = text,
                    updatedAt = System.currentTimeMillis()
                )
                db.noteDao().update(updatedNote)
            }

            loadNoteForDate(selectedDate)

            Toast.makeText(
                this@MainActivity,
                "Заметка сохранена",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    private fun deleteNote() {
        lifecycleScope.launch {
            val existing = db.noteDao().getNoteByDate(selectedDate)

            if (existing != null) {
                db.noteDao().delete(existing)
                currentNote = null
                binding.etNote.setText("")
                binding.tvSavedNote.text = "На эту дату заметки нет"

                Toast.makeText(
                    this@MainActivity,
                    "Заметка удалена",
                    Toast.LENGTH_SHORT
                ).show()
            } else {
                Toast.makeText(
                    this@MainActivity,
                    "Удалять нечего",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    private fun showHolidayDialog(calendar: Calendar) {
        val holiday = HolidayProvider.getHoliday(calendar)

        if (holiday.isNotEmpty()) {
            AlertDialog.Builder(this)
                .setTitle("🎉 Праздник дня")
                .setMessage("Сегодня:\n\n$holiday")
                .setPositiveButton("Класс!") { dialog, _ ->
                    dialog.dismiss()
                }
                .show()
        }
    }
}