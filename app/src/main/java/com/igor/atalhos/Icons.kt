package com.igor.atalhos

import androidx.annotation.DrawableRes

data class BuiltinIcon(val id: String, val label: String, @DrawableRes val res: Int)

/** Galeria de ícones de linha incluídos no app (Material Symbols, traço simples). */
object BuiltinIcons {
    val all: List<BuiltinIcon> = listOf(
        BuiltinIcon("music", "Música", R.drawable.ic_sym_music),
        BuiltinIcon("headphones", "Fones", R.drawable.ic_sym_headphones),
        BuiltinIcon("mic", "Microfone", R.drawable.ic_sym_mic),
        BuiltinIcon("radio", "Rádio", R.drawable.ic_sym_radio),
        BuiltinIcon("chat", "Chat", R.drawable.ic_sym_chat),
        BuiltinIcon("message", "Mensagem", R.drawable.ic_sym_message),
        BuiltinIcon("phone", "Telefone", R.drawable.ic_sym_phone),
        BuiltinIcon("video", "Vídeo", R.drawable.ic_sym_video),
        BuiltinIcon("mail", "E-mail", R.drawable.ic_sym_mail),
        BuiltinIcon("forum", "Fórum", R.drawable.ic_sym_forum),
        BuiltinIcon("camera", "Câmera", R.drawable.ic_sym_camera),
        BuiltinIcon("photo", "Foto", R.drawable.ic_sym_photo),
        BuiltinIcon("gallery", "Galeria", R.drawable.ic_sym_gallery),
        BuiltinIcon("map", "Mapa", R.drawable.ic_sym_map),
        BuiltinIcon("place", "Lugar", R.drawable.ic_sym_place),
        BuiltinIcon("navigation", "Navegação", R.drawable.ic_sym_navigation),
        BuiltinIcon("car", "Carro", R.drawable.ic_sym_car),
        BuiltinIcon("flight", "Avião", R.drawable.ic_sym_flight),
        BuiltinIcon("bank", "Banco", R.drawable.ic_sym_bank),
        BuiltinIcon("card", "Cartão", R.drawable.ic_sym_card),
        BuiltinIcon("cart", "Compras", R.drawable.ic_sym_cart),
        BuiltinIcon("store", "Loja", R.drawable.ic_sym_store),
        BuiltinIcon("wallet", "Carteira", R.drawable.ic_sym_wallet),
        BuiltinIcon("games", "Jogos", R.drawable.ic_sym_games),
        BuiltinIcon("sport", "Esporte", R.drawable.ic_sym_sport),
        BuiltinIcon("movie", "Filme", R.drawable.ic_sym_movie),
        BuiltinIcon("tv", "TV", R.drawable.ic_sym_tv),
        BuiltinIcon("play", "Play", R.drawable.ic_sym_play),
        BuiltinIcon("calendar", "Calendário", R.drawable.ic_sym_calendar),
        BuiltinIcon("alarm", "Alarme", R.drawable.ic_sym_alarm),
        BuiltinIcon("clock", "Relógio", R.drawable.ic_sym_clock),
        BuiltinIcon("notes", "Notas", R.drawable.ic_sym_notes),
        BuiltinIcon("book", "Livro", R.drawable.ic_sym_book),
        BuiltinIcon("home", "Casa", R.drawable.ic_sym_home),
        BuiltinIcon("work", "Trabalho", R.drawable.ic_sym_work),
        BuiltinIcon("school", "Escola", R.drawable.ic_sym_school),
        BuiltinIcon("person", "Pessoa", R.drawable.ic_sym_person),
        BuiltinIcon("globe", "Internet", R.drawable.ic_sym_globe),
        BuiltinIcon("settings", "Ajustes", R.drawable.ic_sym_settings),
        BuiltinIcon("bolt", "Lanterna", R.drawable.ic_sym_bolt),
        BuiltinIcon("cloud", "Nuvem", R.drawable.ic_sym_cloud),
        BuiltinIcon("sun", "Sol", R.drawable.ic_sym_sun),
        BuiltinIcon("heart", "Coração", R.drawable.ic_sym_heart),
        BuiltinIcon("star", "Estrela", R.drawable.ic_sym_star),
        BuiltinIcon("wifi", "Wi-Fi", R.drawable.ic_sym_wifi),
    )

    fun byId(id: String): BuiltinIcon? = all.find { it.id == id }
}
