package com.example.myapplication

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.storage.FirebaseStorage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout
import java.time.LocalDate
import java.time.format.DateTimeFormatter

class LibraryViewModel(application: Application) : AndroidViewModel(application) {
    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()
    
    // Exception handler to prevent crashes
    private val exceptionHandler = kotlinx.coroutines.CoroutineExceptionHandler { _, throwable ->
        android.util.Log.e("LibraryVM", "Caught crash: ${throwable.message}")
        viewModelScope.launch {
            _statusMessage.emit("Network error occurred. Please try again.")
            _uploadProgress.value = null
        }
    }
    
    // Status message for UI feedback
    private val _statusMessage = MutableSharedFlow<String>()
    val statusMessage = _statusMessage.asSharedFlow()
    private val groupsCollection = db.collection("groups")
    private var groupListener: ListenerRegistration? = null
    private var booksListener: ListenerRegistration? = null
    
    private val prefs = application.getSharedPreferences("library_prefs", Context.MODE_PRIVATE)

    private val _books = MutableStateFlow<List<Book>>(emptyList())
    val books = _books.asStateFlow()

    private val _members = MutableStateFlow<List<Member>>(emptyList())
    val members = _members.asStateFlow()

    private val _pendingMembers = MutableStateFlow<List<Member>>(emptyList())
    val pendingMembers = _pendingMembers.asStateFlow()

    private val _currentGroup = MutableStateFlow<LibraryGroup?>(null)
    val currentGroup = _currentGroup.asStateFlow()

    private val _deepLinkCode = MutableStateFlow<String?>(null)
    val deepLinkCode = _deepLinkCode.asStateFlow()

    private val _isLoggedIn = MutableStateFlow(false)
    val isLoggedIn = _isLoggedIn.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery = _searchQuery.asStateFlow()

    private val _currentFilter = MutableStateFlow("all")
    val currentFilter = _currentFilter.asStateFlow()

    private val _userRole = MutableStateFlow<UserRole?>(null)
    val userRole = _userRole.asStateFlow()

    private val _userProfile = MutableStateFlow(UserProfile())
    val userProfile = _userProfile.asStateFlow()

    private val _isProfileComplete = MutableStateFlow(false)
    val isProfileComplete = _isProfileComplete.asStateFlow()

    private val _uploadProgress = MutableStateFlow<Float?>(null)
    val uploadProgress = _uploadProgress.asStateFlow()

    private val _addBookSuccess = MutableSharedFlow<Boolean>()
    val addBookSuccess = _addBookSuccess.asSharedFlow()

    private val _uploadError = MutableStateFlow<String?>(null)
    val uploadError = _uploadError.asStateFlow()

    // Helper for non-state updates in background
    private fun <T> MutableStateFlow<T>.postValue(value: T) {
        this.value = value
    }

    private val _isSaving = MutableStateFlow(false)
    val isSaving = _isSaving.asStateFlow()

    val filteredBooks = combine(_books, _searchQuery, _currentFilter) { books, query, filter ->
        val today = LocalDate.now()
        books.filter { book ->
            val effectiveStatus = getEffectiveStatus(book, today)
            val matchesFilter = filter == "all" || effectiveStatus.name.lowercase() == filter
            val matchesSearch = query.isEmpty() || 
                    book.title.contains(query, ignoreCase = true) || 
                    book.author.contains(query, ignoreCase = true) ||
                    book.barcode.contains(query, ignoreCase = true)
            matchesFilter && matchesSearch
        }
    }

    val overdueBooks = _books.map { books ->
        val today = LocalDate.now()
        books.filter { getEffectiveStatus(it, today) == BookStatus.OVERDUE }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(), emptyList())

    val onLoanBooks = _books.map { books ->
        books.filter { it.status == BookStatus.BORROWED }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(), emptyList())

    init {
        // Sign in anonymously to allow Firebase rules to work
        if (auth.currentUser == null) {
            auth.signInAnonymously()
                .addOnSuccessListener {
                    android.util.Log.d("LibraryVM", "Firebase Anonymous Auth Success")
                }
                .addOnFailureListener { e ->
                    android.util.Log.e("LibraryVM", "Firebase Anonymous Auth Failed: ${e.message}")
                }
        }

        // Load saved group on startup
        val savedCode = prefs.getString("saved_group_code", null)
        val savedRole = prefs.getString("saved_user_role", null)
        val savedLogin = prefs.getBoolean("is_logged_in", false)
        
        // Load profile info
        val incharge = prefs.getString("profile_incharge", "") ?: ""
        val mobile = prefs.getString("profile_mobile", "") ?: ""
        val institution = prefs.getString("profile_institution", "") ?: ""
        val sName = prefs.getString("profile_student_name", "") ?: ""
        val sClass = prefs.getString("profile_student_class", "") ?: ""
        val sId = prefs.getString("profile_student_id", "") ?: ""
        _userProfile.value = UserProfile(incharge, mobile, institution, sName, sClass, sId)

        checkProfileCompletion()

        // CHANGE: Fresh users now see the Login screen by default
        if (savedRole != null && savedRole.isNotEmpty() && savedRole != "null") {
            try {
                val role = UserRole.valueOf(savedRole)
                _userRole.value = role
                _isLoggedIn.value = if (role == UserRole.STUDENT) true else savedLogin
            } catch (e: Exception) {
                _userRole.value = UserRole.LEADER
                _isLoggedIn.value = false
            }
        } else {
            // Default to Leader mode so Login Screen is the "first thing"
            _userRole.value = UserRole.LEADER
            _isLoggedIn.value = false
        }

        val activeRole = _userRole.value
        if (savedCode != null && activeRole != null) {
            observeGroup(savedCode)
        }
    }



    fun setUserRole(role: UserRole) {
        _userRole.value = role
        if (role == UserRole.STUDENT) {
            _isLoggedIn.value = true
            prefs.edit().putString("saved_user_role", role.name).apply()
        }
    }

    fun clearUserRole() {
        _userRole.value = null
        prefs.edit().remove("saved_user_role").apply()
        _isLoggedIn.value = false
        _isProfileComplete.value = false
        _uploadError.value = null
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setFilter(filter: String) {
        _currentFilter.value = filter
    }

    fun setDeepLinkCode(code: String?) {
        _deepLinkCode.value = code
    }

    fun login(username: String, password: String): Boolean {
        // Validation: skec1427 / demo@123
        return if (username == "skec1427" && password == "demo@123") {
            _isLoggedIn.value = true
            prefs.edit().apply {
                putBoolean("is_logged_in", true)
                putString("saved_user_role", UserRole.LEADER.name)
            }.apply()
            true
        } else {
            false
        }
    }

    fun addBook(title: String, author: String, barcode: String, coverUri: String? = null, borrowedBy: String? = null, studentClass: String? = null) {
        val groupCode = _currentGroup.value?.code
        if (groupCode == null) {
            android.util.Log.e("LibraryVM", "Cannot add book: No group code found.")
            return
        }
        
        _isSaving.value = true
        _uploadError.value = null
        _uploadProgress.value = null
        
        // Use SupervisorJob or a try-catch to ensure one failure doesn't kill the whole ViewModel
        viewModelScope.launch(Dispatchers.IO + exceptionHandler) {
            try {
                // Ensure user is signed in before uploading
                if (auth.currentUser == null) {
                    android.util.Log.d("LibraryVM", "Waiting for anonymous sign-in...")
                    try {
                        auth.signInAnonymously().await()
                        kotlinx.coroutines.delay(500)
                    } catch (e: Exception) {
                        _uploadError.postValue("Auth failed: ${e.message}. Check Firebase Auth is enabled.")
                        return@launch
                    }
                }
                
                var finalCoverUrl: String? = null
                
                // Upload image to Firebase Storage if a local URI is provided
                if (coverUri != null && (coverUri.startsWith("content://") || coverUri.startsWith("file://"))) {
                    try {
                        _uploadProgress.value = 0f
                        val uri = android.net.Uri.parse(coverUri)
                        
                        // VERIFY URI: Ensure we can read the file before uploading
                        val inputStream = getApplication<Application>().contentResolver.openInputStream(uri)
                        if (inputStream == null) {
                            throw Exception("Cannot read the captured photo file. URI: $uri")
                        }
                        inputStream.close()

                        val fileName = "books/${java.util.UUID.randomUUID()}.jpg"
                        
                        // Robust Firebase Storage initialization with explicit gs:// prefix
                        val storageInstance = try {
                            val bucket = com.google.firebase.FirebaseApp.getInstance().options.storageBucket
                            android.util.Log.d("LibraryVM", "Configured bucket: $bucket")
                            
                            if (bucket.isNullOrEmpty()) {
                                android.util.Log.w("LibraryVM", "No bucket in config, using hardcoded fallback")
                                FirebaseStorage.getInstance("gs://campus-library-5332f.firebasestorage.app")
                            } else {
                                // Ensure the bucket string starts with gs:// for explicit initialization
                                val bucketUrl = if (bucket.startsWith("gs://")) bucket else "gs://$bucket"
                                android.util.Log.d("LibraryVM", "Initializing with URL: $bucketUrl")
                                FirebaseStorage.getInstance(bucketUrl)
                            }
                        } catch (e: Exception) {
                            android.util.Log.e("LibraryVM", "Explicit init failed: ${e.message}")
                            // Final fallback attempts
                            try {
                                FirebaseStorage.getInstance("gs://campus-library-5332f.firebasestorage.app")
                            } catch (e2: Exception) {
                                android.util.Log.e("LibraryVM", "Fallback 1 failed: ${e2.message}")
                                FirebaseStorage.getInstance("gs://campus-library-5332f.appspot.com")
                            }
                        }
                        
                        val storageRef = storageInstance.reference.child(fileName)
                        android.util.Log.d("LibraryVM", "Ready to upload to: ${storageRef.bucket}")
                        
                        val uploadTask = storageRef.putFile(uri)
                        
                        uploadTask.addOnProgressListener { taskSnapshot ->
                            val total = taskSnapshot.totalByteCount
                            if (total > 0) {
                                val progress = (100.0 * taskSnapshot.bytesTransferred / total).toFloat()
                                _uploadProgress.value = progress / 100f
                            }
                        }

                        uploadTask.await()
                        
                        // Safety delay for Firebase indexing
                        kotlinx.coroutines.delay(1000)
                        
                        val downloadUrl = storageRef.downloadUrl.await()
                        finalCoverUrl = downloadUrl.toString()
                        android.util.Log.d("LibraryVM", "STABLE CLOUD URL: $finalCoverUrl")
                    } catch (e: Exception) {
                        android.util.Log.e("LibraryVM", "PHOTO UPLOAD ERROR: ${e.message}")
                        _uploadError.postValue("Photo upload failed: ${e.localizedMessage ?: "Unknown error"}")
                        // CRITICAL: Stop the process if photo upload was intended but failed
                        return@launch 
                    }
                } else {
                    finalCoverUrl = coverUri
                }

                _uploadProgress.value = null

                val newBook = if (borrowedBy != null) {
                    Book(
                        title = title, 
                        author = author, 
                        barcode = barcode,
                        coverUri = finalCoverUrl, 
                        status = BookStatus.BORROWED,
                        studentName = borrowedBy,
                        studentClass = studentClass,
                        dueDate = LocalDate.now().plusDays(14).format(DateTimeFormatter.ISO_LOCAL_DATE)
                    )
                } else {
                    Book(title = title, author = author, barcode = barcode, coverUri = finalCoverUrl)
                }
                
                // CRITICAL: Ensure database save is not cancelled
                kotlinx.coroutines.withContext(kotlinx.coroutines.NonCancellable) {
                    try {
                        groupsCollection.document(groupCode).collection("books").document(newBook.id).set(newBook).await()
                        android.util.Log.d("LibraryVM", "STABLE CLOUD SYNC COMPLETE: ${newBook.title}")
                        _addBookSuccess.emit(true)
                    } catch (e: com.google.firebase.firestore.FirebaseFirestoreException) {
                        android.util.Log.e("LibraryVM", "FIRESTORE ERROR: ${e.code} - ${e.message}")
                        val friendlyError = when(e.code) {
                            com.google.firebase.firestore.FirebaseFirestoreException.Code.PERMISSION_DENIED -> 
                                "Permission Denied: Check your Firebase Database Rules."
                            com.google.firebase.firestore.FirebaseFirestoreException.Code.UNAVAILABLE -> 
                                "Database unavailable. Check your internet."
                            else -> "Database error: ${e.code}"
                        }
                        _uploadError.postValue(friendlyError)
                        _statusMessage.emit("Save failed: $friendlyError")
                    }
                }
            } catch (e: Exception) {
                android.util.Log.e("LibraryVM", "CRITICAL SAVE ERROR: ${e.javaClass.simpleName} - ${e.message}")
                e.printStackTrace()
                val errorMsg = e.localizedMessage ?: "Unknown error"
                
                val friendlyMessage = when {
                    errorMsg.contains("CONFIGURATION_NOT_FOUND") -> 
                        "Firebase Storage configuration not found. Please ensure Storage is enabled in the Firebase Console."
                    errorMsg.contains("restricted") || errorMsg.contains("permission") || errorMsg.contains("denied") ->
                        "PERMISSION DENIED: This operation is restricted by your Firebase Security Rules. Please check your Firestore and Storage Rules in the Firebase Console."
                    else -> "System error: $errorMsg"
                }
                
                _uploadError.postValue(friendlyMessage)
                _statusMessage.emit("Error saving book: $friendlyMessage")
            } finally {
                _isSaving.value = false
                _uploadProgress.value = null
            }
        }
    }

    fun deleteBook(id: String) {
        if (_userRole.value != UserRole.LEADER) return
        val groupCode = _currentGroup.value?.code ?: return
        groupsCollection.document(groupCode).collection("books").document(id).delete()
    }

    fun borrowBook(bookId: String, studentName: String, studentClass: String, studentId: String, days: Int) {
        val groupCode = _currentGroup.value?.code ?: return
        val dueDate = LocalDate.now().plusDays(days.toLong()).format(DateTimeFormatter.ISO_LOCAL_DATE)
        
        groupsCollection.document(groupCode).collection("books").document(bookId).update(
            mapOf(
                "status" to BookStatus.BORROWED,
                "studentName" to studentName,
                "studentClass" to studentClass,
                "studentId" to studentId,
                "dueDate" to dueDate
            )
        )
    }

    fun returnBook(bookId: String) {
        if (_userRole.value != UserRole.LEADER) return
        val groupCode = _currentGroup.value?.code ?: return
        
        groupsCollection.document(groupCode).collection("books").document(bookId).update(
            mapOf(
                "status" to BookStatus.AVAILABLE,
                "studentName" to FieldValue.delete(),
                "studentId" to FieldValue.delete(),
                "dueDate" to FieldValue.delete()
            )
        )
    }

    fun addMember(name: String, studentId: String) {
        if (_userRole.value != UserRole.LEADER) return
        val groupCode = _currentGroup.value?.code ?: return
        val newMember = Member(name = name, studentId = studentId)
        
        groupsCollection.document(groupCode)
            .update("members", FieldValue.arrayUnion(newMember))
    }

    fun removeMember(id: String) {
        if (_userRole.value != UserRole.LEADER) return
        val currentGroupCode = _currentGroup.value?.code ?: return
        val memberToRemove = _members.value.find { it.id == id } ?: return
        
        groupsCollection.document(currentGroupCode)
            .update("members", FieldValue.arrayRemove(memberToRemove))
    }

    fun acceptMember(member: Member) {
        if (_userRole.value != UserRole.LEADER) return
        val currentGroupCode = _currentGroup.value?.code ?: return
        
        db.runTransaction { transaction ->
            val docRef = groupsCollection.document(currentGroupCode)
            transaction.update(docRef, "pendingMembers", FieldValue.arrayRemove(member))
            transaction.update(docRef, "members", FieldValue.arrayUnion(member))
            null
        }
    }

    fun rejectMember(member: Member) {
        if (_userRole.value != UserRole.LEADER) return
        val currentGroupCode = _currentGroup.value?.code ?: return
        
        groupsCollection.document(currentGroupCode)
            .update("pendingMembers", FieldValue.arrayRemove(member))
    }

    suspend fun createGroup(name: String, ownerName: String): String? {
        if (_userRole.value != UserRole.LEADER) return "ERROR_PERMISSION_DENIED"
        return try {
            withTimeout(25000) { 
                val code = generateCode()
                val owner = Member(name = ownerName)
                val newGroup = LibraryGroup(code = code, name = name, ownerId = owner.id, members = listOf(owner))
                
                android.util.Log.d("LibraryVM", "Creating group $code...")
                groupsCollection.document(code).set(newGroup).await()
                android.util.Log.d("LibraryVM", "Group created!")
                
                saveGroupToPrefs(code, UserRole.LEADER)
                observeGroup(code)
                _userRole.value = UserRole.LEADER
                code
            }
        } catch (e: com.google.firebase.firestore.FirebaseFirestoreException) {
            android.util.Log.e("LibraryVM", "Firestore error: ${e.code}")
            if (e.code == com.google.firebase.firestore.FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                _statusMessage.emit("Permission Denied: Check your Firebase Firestore Security Rules.")
                "ERROR_PERMISSION_DENIED"
            } else {
                "ERROR_FIRESTORE_${e.code}"
            }
        } catch (e: kotlinx.coroutines.TimeoutCancellationException) {
            android.util.Log.e("LibraryVM", "Timeout during creation")
            "ERROR_TIMEOUT"
        } catch (e: Exception) {
            android.util.Log.e("LibraryVM", "General error: ${e.message}")
            e.printStackTrace()
            null
        }
    }

    suspend fun joinGroup(code: String, userName: String, studentId: String?): Boolean {
        return try {
            withTimeout(25000) {
                val upperCode = code.uppercase()
                val doc = groupsCollection.document(upperCode).get().await()
                if (doc.exists()) {
                    val newMember = Member(name = userName, studentId = studentId)
                    
                    // Update Firestore: put into pendingMembers first
                    groupsCollection.document(upperCode)
                        .update("pendingMembers", FieldValue.arrayUnion(newMember))
                        .await()
                    
                    saveGroupToPrefs(upperCode, UserRole.STUDENT)
                    observeGroup(upperCode)
                    _userRole.value = UserRole.STUDENT
                    true
                } else {
                    false
                }
            }
        } catch (e: com.google.firebase.firestore.FirebaseFirestoreException) {
            android.util.Log.e("LibraryVM", "Join error: ${e.code}")
            if (e.code == com.google.firebase.firestore.FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                _statusMessage.emit("Join failed: Permission Denied. Check your Firebase Rules.")
            }
            false
        } catch (_: kotlinx.coroutines.TimeoutCancellationException) {
            android.util.Log.e("LibraryVM", "Join timeout")
            false
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    private fun saveGroupToPrefs(code: String, role: UserRole) {
        prefs.edit()
            .putString("saved_group_code", code)
            .putString("saved_user_role", role.name)
            .apply()
    }

    fun updateProfile(incharge: String, mobile: String, institution: String, studentName: String, studentClass: String, studentId: String = "") {
        _userProfile.value = UserProfile(incharge, mobile, institution, studentName, studentClass, studentId)
        prefs.edit().apply {
            putString("profile_incharge", incharge)
            putString("profile_mobile", mobile)
            putString("profile_institution", institution)
            putString("profile_student_name", studentName)
            putString("profile_student_class", studentClass)
            putString("profile_student_id", studentId)
        }.apply()
        checkProfileCompletion()
    }

    private fun checkProfileCompletion() {
        val p = _userProfile.value
        val role = _userRole.value
        _isProfileComplete.value = if (role == UserRole.STUDENT) {
            p.studentName.isNotBlank() && p.studentClass.isNotBlank()
        } else if (role == UserRole.LEADER) {
            p.inchargeName.isNotBlank() && p.institutionName.isNotBlank()
        } else {
            false
        }
    }

    fun completeStudentProfile(name: String, className: String, studentId: String, mobileNumber: String = "") {
        val current = _userProfile.value
        updateProfile(current.inchargeName, mobileNumber, current.institutionName, name, className, studentId)
    }

    fun completeLeaderProfile(name: String, institution: String, mobile: String) {
        val current = _userProfile.value
        updateProfile(name, mobile, institution, current.studentName, current.studentClass, current.studentId)
    }



    fun logout() {
        groupListener?.remove()
        booksListener?.remove()
        prefs.edit().apply {
            remove("is_logged_in")
            remove("saved_group_code")
            remove("saved_user_role") // Clear role to allow re-selection
        }.apply()
        _isLoggedIn.value = false
        _userRole.value = null // Reset to null for SplashScreen selection
        _currentGroup.value = null
        _members.value = emptyList()
        _books.value = emptyList()
        _isProfileComplete.value = false
    }

    private fun observeGroup(code: String) {
        groupListener?.remove()
        groupListener = groupsCollection.document(code).addSnapshotListener { snapshot, e ->
            if (e != null) return@addSnapshotListener
            if (snapshot != null && snapshot.exists()) {
                val group = snapshot.toObject(LibraryGroup::class.java)
                if (group != null) {
                    android.util.Log.d("LibraryVM", "Group updated: ${group.name} (${group.code})")
                    _currentGroup.value = group
                    _members.value = group.members
                    _pendingMembers.value = group.pendingMembers
                }
            }
        }

        booksListener?.remove()
        booksListener = groupsCollection.document(code).collection("books").addSnapshotListener { snapshot, e ->
            if (e != null) {
                android.util.Log.e("LibraryVM", "Books listener error: ${e.message}")
                return@addSnapshotListener
            }
            if (snapshot != null) {
                val booksList = snapshot.toObjects(Book::class.java)
                android.util.Log.d("LibraryVM", "Books list updated: ${booksList.size} books found for group $code")
                _books.value = booksList
            }
        }
    }

    override fun onCleared() {
        groupListener?.remove()
        booksListener?.remove()
    }

    private fun generateCode(): String {
        val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        // Generate a random 6-char code. Collisions are extremely unlikely.
        return (1..6).map { chars.random() }.joinToString("")
    }
}
