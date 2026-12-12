package net.mypapit.solarpvload.data.local.entities

import androidx.room.Entity
import androidx.room.PrimaryKey
import net.mypapit.solarpvload.domain.model.BatteryType
import net.mypapit.solarpvload.domain.model.SolarInputs

@Entity(tableName = "solar_profiles")
data class SolarProfileEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val name: String,
    val notes: String,
    val arrayW: Double,
    val sunHrs: Double,
    val battTypeId: String,
    val volt: Int,
    val capAh: Double,
    val loadW: Double,
    val loadHrs: Double,
    val autonomy: Double,
    val mpptA: Double,
    val eff: Double,
    val verdictStamp: String,
    val updatedAtMillis: Long,
) {
    fun toInputs(): SolarInputs = SolarInputs(
        arrayW = arrayW,
        sunHrs = sunHrs,
        battType = BatteryType.fromId(battTypeId),
        volt = volt,
        capAh = capAh,
        loadW = loadW,
        loadHrs = loadHrs,
        autonomy = autonomy,
        mpptA = mpptA,
        eff = eff,
    )
}
