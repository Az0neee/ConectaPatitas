package com.example.conectapatitas.data.repository

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

class AuthRepository {
    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance() // La base de datos

    // Nueva función que crea la cuenta Y guarda los datos
    suspend fun registrarUsuarioCompleto(
        email: String, pass: String, nombre: String, telefono: String, region: String, ciudad: String
    ): Boolean {
        return try {
            // 1. Crea la cuenta en Firebase Auth
            val result = auth.createUserWithEmailAndPassword(email, pass).await()
            val userId = result.user?.uid

            // 2. Si se creó bien, guarda los datos en Firestore
            if (userId != null) {
                val datosUsuario = hashMapOf(
                    "id" to userId,
                    "nombre" to nombre,
                    "email" to email,
                    "telefono" to telefono,
                    "region" to region,
                    "ciudad" to ciudad
                )
                // Guarda un documento con el ID del usuario en la colección "usuarios"
                db.collection("usuarios").document(userId).set(datosUsuario).await()
            }
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    suspend fun iniciarSesion(email: String, pass: String): Boolean {
        return try {
            auth.signInWithEmailAndPassword(email, pass).await()
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    fun usuarioActual() = auth.currentUser

    // Función para cerrar sesión
    fun cerrarSesion() = auth.signOut()

    // ------------------------------------------------------------------
    // FUNCIONES NUEVAS PARA EL PERFIL (Firestore)
    // ------------------------------------------------------------------

    // 1. Rescata los datos reales del usuario (Nombre, ciudad, bio)
    suspend fun obtenerDatosUsuario(): Map<String, Any>? {
        val userId = auth.currentUser?.uid ?: return null
        return try {
            val documento = db.collection("usuarios").document(userId).get().await()
            documento.data
        } catch (e: Exception) {
            null
        }
    }

    // 2. Guarda la nueva biografía cuando el usuario la edita
    suspend fun actualizarBiografia(nuevaBio: String): Boolean {
        val userId = auth.currentUser?.uid ?: return false
        return try {
            db.collection("usuarios").document(userId).update("biografia", nuevaBio).await()
            true
        } catch (e: Exception) {
            false
        }
    }

    // 3. Rescata las fotos de las mascotas que este usuario ha publicado
    suspend fun obtenerFotosMisMascotas(): List<String> {
        val userId = auth.currentUser?.uid ?: return emptyList()
        return try {
            // Busca en la colección "mascotas" las que tengan tu ID
            val snapshot = db.collection("mascotas").whereEqualTo("idPublicador", userId).get().await()
            // Extrae solo la primera foto de cada mascota para armar la cuadrícula
            snapshot.documents
                .mapNotNull { it.get("fotosUrl") as? List<String> }
                .mapNotNull { it.firstOrNull() }
        } catch (e: Exception) {
            emptyList()
        }
    }
}