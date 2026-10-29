package com.example.calendardemo

import android.app.Dialog
import android.os.Bundle
import android.view.View
import android.view.Gravity
import android.view.WindowManager
import android.widget.RadioGroup
import androidx.appcompat.widget.SwitchCompat
import androidx.fragment.app.DialogFragment
import androidx.fragment.app.FragmentManager

class VideoSettingsDialogFragment : DialogFragment() {

    interface OnVideoSettingsListener {
        fun onClearScreenClick()
        fun onFloatingWindowChanged(enabled: Boolean)
        fun onPlaybackSpeedChanged(speed: Float)
    }

    var listener: OnVideoSettingsListener? = null

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val dialog = Dialog(requireContext())
        val view = layoutInflater.inflate(
            R.layout.dialog_video_settings,
            null
        )

        dialog.setContentView(view)

        view.findViewById<View>(R.id.rowClearScreen).setOnClickListener {
            listener?.onClearScreenClick()
        }

        val floatingWindowSwitch = view.findViewById<SwitchCompat>(R.id.switchFloatingWindow)
        floatingWindowSwitch.setOnCheckedChangeListener { _, isChecked ->
            listener?.onFloatingWindowChanged(isChecked)
        }
        view.findViewById<View>(R.id.rowFloatingWindow).setOnClickListener {
            floatingWindowSwitch.toggle()
        }

        view.findViewById<RadioGroup>(R.id.groupPlaybackSpeed)
            .setOnCheckedChangeListener { _, checkedId ->
                val speed = when (checkedId) {
                    R.id.speedNormal -> 1.0f
                    R.id.speed125 -> 1.25f
                    R.id.speed150 -> 1.5f
                    R.id.speed200 -> 2.0f
                    R.id.speed300 -> 3.0f
                    else -> return@setOnCheckedChangeListener
                }
                listener?.onPlaybackSpeedChanged(speed)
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
        @JvmStatic
        @JvmOverloads
        fun show(
            fragmentManager: FragmentManager,
            listener: OnVideoSettingsListener? = null
        ) {
            VideoSettingsDialogFragment().apply {
                this.listener = listener
            }.show(
                fragmentManager,
                "VideoSettingsDialog"
            )
        }
    }
}
