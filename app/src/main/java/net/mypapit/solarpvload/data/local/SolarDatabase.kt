package net.mypapit.solarpvload.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import net.mypapit.solarpvload.data.local.entities.ApplianceLoadEntity
import net.mypapit.solarpvload.data.local.entities.SolarProfileEntity

@Database(
    entities = [SolarProfileEntity::class, ApplianceLoadEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class SolarDatabase : RoomDatabase() {
    abstract fun solarDao(): SolarDao

    companion object {
        @Volatile
        private var instance: SolarDatabase? = null

        fun getInstance(context: Context): SolarDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    SolarDatabase::class.java,
                    "solar_pv_load.db",
                ).build().also { instance = it }
            }
    }
}
