package com.example.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface UserIdentityDao {
    @Query("SELECT * FROM user_identity LIMIT 1")
    fun getUserIdentity(): Flow<UserIdentity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUserIdentity(userIdentity: UserIdentity)

    @Query("DELETE FROM user_identity")
    suspend fun clearUserIdentity()
}

@Dao
interface ContactDao {
    @Query("SELECT * FROM contacts ORDER BY handle ASC")
    fun getAllContacts(): Flow<List<Contact>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertContact(contact: Contact)

    @Query("DELETE FROM contacts WHERE uuid = :uuid")
    suspend fun deleteContactByUuid(uuid: String)
}

@Dao
interface CallHistoryDao {
    @Query("SELECT * FROM call_history ORDER BY timestamp DESC")
    fun getAllCalls(): Flow<List<CallRecord>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCallRecord(callRecord: CallRecord)

    @Query("DELETE FROM call_history")
    suspend fun clearCallHistory()
}
