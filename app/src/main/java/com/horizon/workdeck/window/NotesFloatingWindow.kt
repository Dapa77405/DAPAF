package com.horizon.workdeck.window

import android.annotation.SuppressLint
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.TextView
import com.horizon.workdeck.R
import com.horizon.workdeck.data.LocalStorageRepository
import com.horizon.workdeck.data.SavedNote

class NotesFloatingWindow(
    context: Context,
    windowManager: WindowManager,
    private val repository: LocalStorageRepository,
    onWindowClosed: (String) -> Unit
) : BaseFloatingWindow(
    context = context,
    windowManager = windowManager,
    title = "Quick Notes",
    bubbleIconRes = R.drawable.ic_notes,
    startAsBubble = false,
    onWindowClosed = onWindowClosed
) {
    private val saveHandler = Handler(Looper.getMainLooper())
    private var pendingSaveRunnable: Runnable? = null
    private var etNoteBody: EditText? = null

    @SuppressLint("ClickableViewAccessibility")
    override fun onCreateContentView(container: FrameLayout): View {
        val view = LayoutInflater.from(context).inflate(R.layout.view_window_notes, container, false)
        val editText = view.findViewById<EditText>(R.id.etNoteContent)
        val tvStatus = view.findViewById<TextView>(R.id.tvNoteSaveStatus)
        etNoteBody = editText

        val existingNote = repository.getNoteById(windowId) ?: repository.getLatestNote()
        if (existingNote != null) {
            editText.setText(existingNote.content)
            editText.setSelection(editText.text.length)
        }

        editText.setOnTouchListener { _, event ->
            if (event.action == MotionEvent.ACTION_DOWN) {
                setFocusable(true)
            }
            false
        }

        editText.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                tvStatus.text = "Menyimpan..."
            }

            override fun afterTextChanged(s: Editable?) {
                val content = s?.toString().orEmpty()
                pendingSaveRunnable?.let { saveHandler.removeCallbacks(it) }
                pendingSaveRunnable = Runnable {
                    saveImmediately(content)
                    tvStatus.text = "Tersimpan lokal (${content.length} kar.)"
                }
                saveHandler.postDelayed(pendingSaveRunnable!!, 300L)
            }
        })

        return view
    }

    private fun saveImmediately(content: String) {
        repository.saveNote(
            SavedNote(
                id = windowId,
                title = "Catatan Cepat",
                content = content,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    override fun onWindowDestroyed() {
        pendingSaveRunnable?.let { saveHandler.removeCallbacks(it) }
        etNoteBody?.text?.toString()?.let { saveImmediately(it) }
    }
}
