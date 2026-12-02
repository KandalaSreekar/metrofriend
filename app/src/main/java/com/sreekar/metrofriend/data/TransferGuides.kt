package com.sreekar.metrofriend.data

import com.sreekar.metrofriend.stations.TransferKey
import kotlinx.coroutines.flow.StateFlow
import java.io.File

data class GuideStep(val id: String, val text: String, val photo: String?)

interface TransferGuideRepository {
    val guides: StateFlow<Map<String, List<GuideStep>>>
    fun steps(key: TransferKey): List<GuideStep> = guides.value[key.id].orEmpty()
    fun save(key: TransferKey, steps: List<GuideStep>)
    fun newCaptureFile(): File
    suspend fun storePhoto(capture: File): String?
    fun photoFile(name: String): File
    suspend fun export(): File
}
