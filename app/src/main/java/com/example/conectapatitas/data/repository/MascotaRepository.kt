package com.example.conectapatitas.data.repository

import android.net.Uri
import com.example.conectapatitas.data.model.Mascota
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.storage.FirebaseStorage
import kotlinx.coroutines.tasks.await
import java.util.UUID

class MascotaRepository {
    private val db = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()
    private val storage = FirebaseStorage.getInstance()

    suspend fun publicarMascota(
        nombre: String, especie: String, raza: String,
        region: String, ciudad: String, descripcion: String,
        fotoUri: Uri?
    ): Boolean {
        val userId = auth.currentUser?.uid ?: return false
        val idMascota = UUID.randomUUID().toString()
        var urlFinalImagen = ""

        return try {
            // 1. SUBIR FOTO A STORAGE
            if (fotoUri != null) {
                val ref = storage.reference.child("mascotas/$idMascota.jpg")
                ref.putFile(fotoUri).await()
                urlFinalImagen = ref.downloadUrl.await().toString()
            }

            // 2. GUARDAR DATOS EN FIRESTORE
            val mascota = Mascota(
                id = idMascota,
                nombre = nombre,
                especie = especie,
                raza = raza,
                region = region,
                ciudad = ciudad,
                descripcion = descripcion,
                idPublicador = userId,
                fotosUrl = if (urlFinalImagen.isNotEmpty()) listOf(urlFinalImagen) else emptyList(),
                likes = 0
            )

            db.collection("mascotas").document(idMascota).set(mascota).await()
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    suspend fun obtenerTodasLasMascotas(): List<Mascota> {
        return try {
            val snapshot = db.collection("mascotas").get().await()
            snapshot.toObjects(Mascota::class.java)
        } catch (e: Exception) {
            emptyList()
        }
    }
}