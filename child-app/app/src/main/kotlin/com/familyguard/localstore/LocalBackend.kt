package com.familyguard.localstore

/**
 * Drop-in, local-only replacement for the small part of the Firebase
 * Firestore/Auth API this project used. It matches method names/shapes
 * so the rest of the codebase needs no changes beyond its import lines.
 *
 * IMPORTANT: this does not sync anything between devices. Every call here
 * is a no-op or returns empty/default data, kept in memory only for the
 * current process. Parent <-> child communication (messages, location,
 * commands, pairing, etc.) will NOT work until you wire in a real backend
 * (Firebase, your own server, etc.) and point these classes - or your own
 * replacement - at it.
 */

class FirebaseFirestore private constructor() {
    companion object {
        private val instance = FirebaseFirestore()
        fun getInstance(): FirebaseFirestore = instance
    }

    fun collection(path: String): CollectionReference = CollectionReference()
}

class CollectionReference {
    fun document(): DocumentReference = DocumentReference()
    fun document(id: String): DocumentReference = DocumentReference()
    fun whereEqualTo(field: String, value: Any?): CollectionReference = this
    fun orderBy(field: String): CollectionReference = this
    fun add(data: Map<String, Any?>): LocalTask<DocumentReference> = LocalTask(DocumentReference())
    fun get(): LocalTask<QuerySnapshot> = LocalTask(QuerySnapshot())
    fun addSnapshotListener(listener: (QuerySnapshot?, Exception?) -> Unit): ListenerRegistration {
        listener(QuerySnapshot(), null)
        return ListenerRegistration()
    }
}

class DocumentReference {
    val id: String = "local"
    val reference: DocumentReference get() = this

    fun collection(path: String): CollectionReference = CollectionReference()
    fun set(data: Map<String, Any?>) { /* no-op: nothing is persisted or sent anywhere */ }
    fun update(vararg fieldsAndValues: Any?) { /* no-op */ }
    fun update(field: String, value: Any?) { /* no-op */ }
    fun get(): LocalTask<DocumentSnapshot> = LocalTask(DocumentSnapshot())
    fun addSnapshotListener(listener: (DocumentSnapshot?, Exception?) -> Unit): ListenerRegistration {
        listener(DocumentSnapshot(), null)
        return ListenerRegistration()
    }
}

class DocumentSnapshot {
    fun getString(field: String): String? = null
    fun getDouble(field: String): Double? = null
    fun getLong(field: String): Long? = null
    fun getBoolean(field: String): Boolean? = null
    fun get(field: String): Any? = null
}

class QuerySnapshot {
    val documents: List<DocumentSnapshot> = emptyList()
    val documentChanges: List<DocumentChange> = emptyList()
}

class DocumentChange {
    val document: DocumentSnapshot = DocumentSnapshot()
}

class LocalTask<T>(private val result: T) {
    fun addOnSuccessListener(listener: (T) -> Unit): LocalTask<T> {
        listener(result)
        return this
    }
}

class ListenerRegistration {
    fun remove() {}
}

class FirebaseAuth private constructor() {
    companion object {
        private val instance = FirebaseAuth()
        fun getInstance(): FirebaseAuth = instance
    }

    val currentUser: FirebaseUser? get() = FirebaseUser()
    fun signInAnonymously(): LocalTask<Unit> = LocalTask(Unit)
}

class FirebaseUser {
    val uid: String = "local-device-user"
}
