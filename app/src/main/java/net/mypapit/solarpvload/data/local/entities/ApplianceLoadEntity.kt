package net.mypapit.solarpvload.data.local.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "appliance_loads")
data class ApplianceLoadEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val name: String,
    val watts: Double,
    val hoursPerDay: Double,
    val quantity: Int = 1,
    val enabled: Boolean = true,
) {
    val dailyWh: Double
        get() = if (enabled) watts * hoursPerDay * quantity else 0.0
}
