package net.mypapit.solarpvload.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow
import net.mypapit.solarpvload.data.local.entities.ApplianceLoadEntity
import net.mypapit.solarpvload.data.local.entities.SolarProfileEntity

@Dao
interface SolarDao {
    @Query("SELECT * FROM solar_profiles ORDER BY updatedAtMillis DESC")
    fun observeProfiles(): Flow<List<SolarProfileEntity>>

    @Query("SELECT COUNT(*) FROM solar_profiles")
    suspend fun countProfiles(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProfile(profile: SolarProfileEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProfiles(profiles: List<SolarProfileEntity>)

    @Query("DELETE FROM solar_profiles WHERE id = :profileId")
    suspend fun deleteProfile(profileId: Long)

    @Query("SELECT * FROM appliance_loads ORDER BY id ASC")
    fun observeAppliances(): Flow<List<ApplianceLoadEntity>>

    @Query("SELECT COUNT(*) FROM appliance_loads")
    suspend fun countAppliances(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAppliance(appliance: ApplianceLoadEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAppliances(appliances: List<ApplianceLoadEntity>)

    @Update
    suspend fun updateAppliance(appliance: ApplianceLoadEntity)

    @Query("DELETE FROM appliance_loads WHERE id = :applianceId")
    suspend fun deleteAppliance(applianceId: Long)
}
