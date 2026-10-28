package com.example.calendardemo

import android.app.Dialog
import android.os.Bundle
import android.view.Gravity
import android.view.WindowManager
import android.widget.RadioGroup
import androidx.fragment.app.DialogFragment
import androidx.fragment.app.FragmentManager

class VideoSettingsDialogFragment : DialogFragment() {


    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val dialog = Dialog(requireContext())
        val view = layoutInflater.inflate(
            R.layout.dialog_video_settings,
            null
        )

        dialog.setContentView(view)

        view.findViewById<RadioGroup>(R.id.groupPlaybackSpeed)
            .setOnCheckedChangeListener { _, checkedId ->
                when (checkedId) {
                    R.id.speedNormal -> { /* 1.0 倍速 */ }
                    R.id.speed125 -> { /* 1.25 倍速 */ }
                    R.id.speed150 -> { /* 1.5 倍速 */ }
                    R.id.speed200 -> { /* 2.0 倍速 */ }
                    R.id.speed300 -> { /* 3.0 倍速 */ }
                }
            }

        return dialog
    }


    override fun onStart() {
        super.onStart()

        dialog?.window?.apply {
            setBackgroundDrawableResource(android.R.color.transparent)
            setLayout(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.WRAP_CONTENT
            )
            setGravity(Gravity.BOTTOM)
        }
    }

    companion object {
        fun show(fragmentManager: FragmentManager) {
            VideoSettingsDialogFragment().show(
                fragmentManager,
                "VideoSettingsDialog"
            )
        }
    }
}
