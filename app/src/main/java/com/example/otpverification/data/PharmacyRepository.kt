package com.example.otpverification.data

import android.content.Context
import com.example.otpverification.SessionManager
import kotlin.random.Random

class PharmacyRepository(context: Context) {

    private val db = PharmacyDatabase.getInstance(context)
    private val medicineDao = db.medicineDao()
    private val cartDao = db.cartDao()
    private val otpSessionDao = db.otpSessionDao()
    private val userSettingsDao = db.userSettingsDao()
    private val appUserDao = db.appUserDao()
    private val noteDao = db.noteDao()

    suspend fun ensureInitialData() {
        if (medicineDao.count() == 0) {
            medicineDao.insertAll(defaultMedicines())
        }

        if (userSettingsDao.getSettings() == null) {
            userSettingsDao.upsert(UserSettingsEntity())
        }
    }

    suspend fun generateDemoOtp(email: String): String {
        ensureInitialData()
        val normalizedEmail = email.trim().lowercase()
        val otp = Random.nextInt(100000, 1_000_000).toString()
        otpSessionDao.upsert(
            OtpSessionEntity(
                email = normalizedEmail,
                code = otp,
                expiresAt = System.currentTimeMillis() + OTP_EXPIRATION_MS,
                verified = false
            )
        )
        return otp
    }

    suspend fun verifyDemoOtp(email: String, code: String): VerificationResult {
        val normalizedEmail = email.trim().lowercase()
        val session = otpSessionDao.getByEmail(normalizedEmail)
            ?: return VerificationResult(false, "No code found for this email. Please request a new code.")

        if (System.currentTimeMillis() > session.expiresAt) {
            return VerificationResult(false, "This demo code has expired. Request a fresh one.")
        }

        if (session.code != code.trim()) {
            return VerificationResult(false, "That code does not match. Please check the demo code and try again.")
        }

        otpSessionDao.upsert(session.copy(verified = true))
        return VerificationResult(true, "Verified")
    }

    suspend fun getMedicines(query: String = ""): List<MedicineEntity> {
        ensureInitialData()
        return if (query.isBlank()) medicineDao.getAll() else medicineDao.search(query.trim())
    }

    suspend fun getMedicineById(medicineId: Int): MedicineEntity? {
        ensureInitialData()
        return medicineDao.getById(medicineId)
    }

    suspend fun addMedicine(medicine: MedicineEntity) {
        ensureInitialData()
        medicineDao.insert(medicine)
    }

    suspend fun saveMedicine(medicine: MedicineEntity) {
        ensureInitialData()
        medicineDao.insert(medicine)
    }

    suspend fun deleteMedicine(medicineId: Int): Boolean {
        ensureInitialData()
        val medicine = medicineDao.getById(medicineId) ?: return false
        medicineDao.delete(medicine)
        return true
    }

    suspend fun addToCart(medicineId: Int) {
        ensureInitialData()
        val existing = cartDao.getByMedicineId(medicineId)
        if (existing == null) {
            cartDao.upsert(CartItemEntity(medicineId = medicineId, quantity = 1))
        } else {
            cartDao.upsert(existing.copy(quantity = existing.quantity + 1))
        }
    }

    suspend fun updateCartQuantity(medicineId: Int, quantity: Int) {
        val existing = cartDao.getByMedicineId(medicineId) ?: return
        if (quantity <= 0) {
            cartDao.deleteByMedicineId(medicineId)
        } else {
            cartDao.upsert(existing.copy(quantity = quantity))
        }
    }

    suspend fun removeFromCart(medicineId: Int) {
        cartDao.deleteByMedicineId(medicineId)
    }

    suspend fun getCartItems(): List<CartItemWithMedicine> {
        ensureInitialData()
        return cartDao.getCartItems()
    }

    suspend fun clearCart() {
        cartDao.clearAll()
    }

    suspend fun getCartCount(): Int = cartDao.getCartCount()

    suspend fun getMedicineCount(): Int {
        ensureInitialData()
        return medicineDao.count()
    }

    suspend fun getCartTotal(): Double = getCartItems().sumOf { it.lineTotal }

    suspend fun getSettings(): UserSettingsEntity {
        ensureInitialData()
        return userSettingsDao.getSettings() ?: UserSettingsEntity()
    }

    suspend fun registerUser(email: String, isAdmin: Boolean) {
        val normalized = email.trim().lowercase()
        if (normalized.isBlank()) return

        appUserDao.upsert(
            AppUserEntity(
                email = normalized,
                roleLabel = if (isAdmin) "Admin" else "User",
                lastSeenAt = System.currentTimeMillis(),
                acceptedTerms = false,
                acceptedTermsAt = 0L
            )
        )
    }

    suspend fun getOrCreateUserForSession(email: String): AppUserEntity? {
        val normalized = email.trim().lowercase()
        if (normalized.isBlank()) return null

        val existingUser = appUserDao.getByEmail(normalized)
        val sessionUser = if (existingUser != null) {
            existingUser.copy(lastSeenAt = System.currentTimeMillis())
        } else {
            AppUserEntity(
                email = normalized,
                roleLabel = if (normalized.equals(SessionManager.ADMIN_EMAIL, ignoreCase = true)) {
                    "Admin"
                } else {
                    "User"
                },
                lastSeenAt = System.currentTimeMillis(),
                acceptedTerms = false,
                acceptedTermsAt = 0L
            )
        }

        appUserDao.upsert(sessionUser)
        return sessionUser
    }

    suspend fun getAllUsers(): List<AppUserEntity> {
        return appUserDao.getAll()
    }

    suspend fun getUserByEmail(email: String): AppUserEntity? {
        val normalizedEmail = email.trim().lowercase()
        if (normalizedEmail.isBlank()) return null
        return appUserDao.getByEmail(normalizedEmail)
    }

    suspend fun hasAcceptedTerms(email: String): Boolean {
        return getUserByEmail(email)?.acceptedTerms == true
    }

    suspend fun acceptTerms(email: String): AppUserEntity {
        val normalizedEmail = email.trim().lowercase()
        val existingUser = appUserDao.getByEmail(normalizedEmail)
        val now = System.currentTimeMillis()
        val updatedUser = if (existingUser != null) {
            existingUser.copy(
                acceptedTerms = true,
                acceptedTermsAt = if (existingUser.acceptedTermsAt > 0L) existingUser.acceptedTermsAt else now,
                lastSeenAt = now
            )
        } else {
            AppUserEntity(
                email = normalizedEmail,
                roleLabel = if (normalizedEmail.equals(SessionManager.ADMIN_EMAIL, ignoreCase = true)) {
                    "Admin"
                } else {
                    "User"
                },
                lastSeenAt = now,
                acceptedTerms = true,
                acceptedTermsAt = now
            )
        }
        appUserDao.upsert(updatedUser)
        return updatedUser
    }

    suspend fun createUser(email: String, roleLabel: String): AppUserEntity {
        val normalizedEmail = email.trim().lowercase()
        val normalizedRole = normalizeRole(roleLabel, normalizedEmail)
        val user = AppUserEntity(
            email = normalizedEmail,
            roleLabel = normalizedRole,
            lastSeenAt = System.currentTimeMillis(),
            acceptedTerms = false,
            acceptedTermsAt = 0L
        )
        appUserDao.upsert(user)
        return user
    }

    suspend fun updateUser(existingEmail: String, updatedEmail: String, roleLabel: String): AppUserEntity {
        val normalizedExistingEmail = existingEmail.trim().lowercase()
        val normalizedUpdatedEmail = updatedEmail.trim().lowercase()
        val existingUser = appUserDao.getByEmail(normalizedExistingEmail)
        val normalizedRole = normalizeRole(roleLabel, normalizedUpdatedEmail)

        val updatedUser = AppUserEntity(
            email = normalizedUpdatedEmail,
            roleLabel = normalizedRole,
            lastSeenAt = existingUser?.lastSeenAt ?: System.currentTimeMillis(),
            acceptedTerms = existingUser?.acceptedTerms ?: false,
            acceptedTermsAt = existingUser?.acceptedTermsAt ?: 0L
        )

        if (normalizedExistingEmail != normalizedUpdatedEmail) {
            appUserDao.deleteByEmail(normalizedExistingEmail)
        }
        appUserDao.upsert(updatedUser)
        return updatedUser
    }

    suspend fun deleteUser(email: String) {
        appUserDao.deleteByEmail(email.trim().lowercase())
    }

    suspend fun saveSettings(settings: UserSettingsEntity) {
        userSettingsDao.upsert(settings)
    }

    suspend fun getNotes(query: String = ""): List<NoteEntity> {
        ensureInitialData()
        return if (query.isBlank()) noteDao.getAll() else noteDao.searchByTitle(query.trim())
    }

    suspend fun saveNote(note: NoteEntity): NoteEntity {
        ensureInitialData()
        val timestamp = System.currentTimeMillis()
        val savedNote = note.copy(
            title = note.title.trim(),
            content = note.content.trim(),
            updatedAt = timestamp
        )
        val savedId = noteDao.upsert(savedNote)
        return savedNote.copy(id = if (savedNote.id == 0) savedId.toInt() else savedNote.id)
    }

    suspend fun deleteNote(noteId: Int): Boolean {
        ensureInitialData()
        val note = noteDao.getById(noteId) ?: return false
        noteDao.delete(note)
        return true
    }

    private fun normalizeRole(roleLabel: String, email: String): String {
        return if (email.equals(SessionManager.ADMIN_EMAIL, ignoreCase = true)) {
            "Admin"
        } else if (roleLabel.equals("Admin", ignoreCase = true)) {
            "Admin"
        } else {
            "User"
        }
    }

    private fun defaultMedicines(): List<MedicineEntity> {
        return listOf(
            MedicineEntity(
                name = "Panadol Extra",
                category = "Painkiller",
                dosage = "500mg tablets",
                price = 180.0,
                stock = Int.MAX_VALUE,
                description = "For headaches, body aches, and mild fever relief.",
                requiresPrescription = false
            ),
            MedicineEntity(
                name = "Amoxicillin",
                category = "Antibiotic",
                dosage = "500mg capsules",
                price = 420.0,
                stock = Int.MAX_VALUE,
                description = "Broad-spectrum antibiotic commonly used for bacterial infections.",
                requiresPrescription = true
            ),
            MedicineEntity(
                name = "Brufen",
                category = "Painkiller",
                dosage = "400mg tablets",
                price = 250.0,
                stock = Int.MAX_VALUE,
                description = "Anti-inflammatory pain relief for muscle pain and fever.",
                requiresPrescription = false
            ),
            MedicineEntity(
                name = "Metronidazole",
                category = "Antibiotic",
                dosage = "400mg tablets",
                price = 160.0,
                stock = Int.MAX_VALUE,
                description = "Used for anaerobic infections and certain stomach infections.",
                requiresPrescription = true
            ),
            MedicineEntity(
                name = "Cetirizine",
                category = "Antihistamine",
                dosage = "10mg tablets",
                price = 150.0,
                stock = Int.MAX_VALUE,
                description = "Helps manage allergies, sneezing, and itchy eyes.",
                requiresPrescription = false
            ),
            MedicineEntity(
                name = "ORS Sachets",
                category = "Hydration",
                dosage = "20.5g sachet",
                price = 60.0,
                stock = Int.MAX_VALUE,
                description = "Oral rehydration salts for dehydration support.",
                requiresPrescription = false
            ),
            MedicineEntity(
                name = "Azithromycin",
                category = "Antibiotic",
                dosage = "250mg tablets",
                price = 650.0,
                stock = Int.MAX_VALUE,
                description = "Macrolide antibiotic often used for respiratory infections.",
                requiresPrescription = true
            ),
            MedicineEntity(
                name = "Diclofenac Gel",
                category = "Painkiller",
                dosage = "30g topical gel",
                price = 330.0,
                stock = Int.MAX_VALUE,
                description = "Topical relief for joint pain, swelling, and back pain.",
                requiresPrescription = false
            )
        )
    }

    data class VerificationResult(
        val isValid: Boolean,
        val message: String
    )

    companion object {
        private const val OTP_EXPIRATION_MS = 3 * 60 * 1000L
    }
}
