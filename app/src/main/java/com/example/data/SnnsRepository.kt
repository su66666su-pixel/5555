package com.example.data

import kotlinx.coroutines.flow.Flow

class SnnsRepository(private val database: AppDatabase) {
    val userIdentity: Flow<UserIdentity?> = database.userIdentityDao().getUserIdentity()
    val allContacts: Flow<List<Contact>> = database.contactDao().getAllContacts()
    val callHistory: Flow<List<CallRecord>> = database.callHistoryDao().getAllCalls()

    suspend fun saveUserIdentity(userIdentity: UserIdentity) {
        database.userIdentityDao().insertUserIdentity(userIdentity)
    }

    suspend fun clearUserIdentity() {
        database.userIdentityDao().clearUserIdentity()
    }

    suspend fun addContact(contact: Contact) {
        database.contactDao().insertContact(contact)
    }

    suspend fun deleteContact(uuid: String) {
        database.contactDao().deleteContactByUuid(uuid)
    }

    suspend fun addCallRecord(callRecord: CallRecord) {
        database.callHistoryDao().insertCallRecord(callRecord)
    }

    suspend fun clearCallHistory() {
        database.callHistoryDao().clearCallHistory()
    }
}
