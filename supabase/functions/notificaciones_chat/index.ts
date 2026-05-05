import { createClient } from 'npm:@supabase/supabase-js@2'
import { initializeApp, cert, getApps } from 'npm:firebase-admin@11.11.1/app'
import { getMessaging } from 'npm:firebase-admin@11.11.1/messaging'

Deno.serve(async (req) => {
  console.log("¡ALELUYA! El Webhook me llamó y me despertó correctamente.");

  try {
    // 1. Inicializar Firebase (Solo la primera vez)
    if (getApps().length === 0) {
      console.log("Iniciando Firebase...");
      const serviceAccountStr = Deno.env.get('FIREBASE_SERVICE_ACCOUNT')
      if (!serviceAccountStr) throw new Error('Falta la llave secreta FIREBASE_SERVICE_ACCOUNT')

      const serviceAccount = JSON.parse(serviceAccountStr)
      initializeApp({ credential: cert(serviceAccount) })
      console.log("Firebase inicializado con éxito.");
    }

    // 2. Leer la información del mensaje recién guardado
    const payload = await req.json()
    const nuevoMensaje = payload.record

    if (!nuevoMensaje) {
        throw new Error("El mensaje llegó vacío desde la base de datos.");
    }

    const chatId = nuevoMensaje.chat_id
    const remitenteId = nuevoMensaje.remitente_id
    const contenido = nuevoMensaje.contenido

    console.log(`Mensaje detectado de: ${remitenteId} en el chat: ${chatId}`);

    // 3. Conectarnos a la base de datos
    const supabaseUrl = Deno.env.get('SUPABASE_URL')!
    const supabaseKey = Deno.env.get('SUPABASE_SERVICE_ROLE_KEY')!
    const supabase = createClient(supabaseUrl, supabaseKey)

    // Buscar la información del chat
    const { data: chat, error: errorChat } = await supabase.from('chats').select('*').eq('id', chatId).single()
    if (errorChat || !chat) {
        throw new Error(`Chat no encontrado. Error: ${JSON.stringify(errorChat)}`);
    }

    // Saber quién es el receptor
    const receptorId = chat.usuario_1_id === remitenteId ? chat.usuario_2_id : chat.usuario_1_id

    // Obtener el Token del celular del receptor
    const { data: receptor } = await supabase.from('perfiles').select('fcm_token').eq('id', receptorId).single()
    const fcmToken = receptor?.fcm_token

    if (!fcmToken) {
      console.log(`Cancelando: El usuario receptor (${receptorId}) no tiene fcm_token guardado.`);
      return new Response('El usuario destino no tiene Token', { status: 200 })
    }

    // Obtener el nombre del remitente
    const { data: perfilRemitente } = await supabase.from('perfiles').select('nombre').eq('id', remitenteId).single()
    const nombreRemitente = perfilRemitente?.nombre || 'Alguien'

    // 4. Armar y disparar la notificación
    const mensajeFirebase = {
      token: fcmToken,
      notification: {
        title: `Nuevo mensaje de ${nombreRemitente} 🐾`,
        body: contenido,
      },
    }

    console.log("Todo listo. Disparando notificación a Firebase...");
    const respuesta = await getMessaging().send(mensajeFirebase)

    console.log('¡ÉXITO ROTUNDO! Notificación enviada al celular. ID:', respuesta)

    return new Response(JSON.stringify({ success: true, message: '¡Notificación enviada!' }), { headers: { 'Content-Type': 'application/json' } })

  } catch (error: any) {
    console.error('ERROR FATAL DEL ROBOT:', error)
    return new Response(JSON.stringify({ error: error.message }), { status: 500, headers: { 'Content-Type': 'application/json' } })
  }
})