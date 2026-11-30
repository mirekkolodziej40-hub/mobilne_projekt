package pl.uczelnia.projekt.network

/** Prosty kontener zależności warstwy sieci: jeden klient HTTP na całą aplikację. */
object ZaleznosciSieci {
    val symulacja = SymulacjaBledow()

    val klient by lazy { utworzKlientaHttp() }

    val alertyApi: AlertyApi by lazy {
        KtorAlertyApi(klient, trybSymulacji = { symulacja.tryb.value })
    }

    val trzesieniaApi: TrzesieniaApi by lazy {
        KtorTrzesieniaApi(klient, trybSymulacji = { symulacja.tryb.value })
    }
}
