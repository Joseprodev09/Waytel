package co.baq360.waytel.data

/** Rutas que paran en cada estación o paradero (por id de estación). */
fun Red.rutasPorParada(): Map<String, List<Ruta>> =
    rutas.flatMap { r -> r.paradas.map { it.estacion.id to r } }
        .groupBy({ it.first }, { it.second })
        .mapValues { (_, rs) -> rs.distinctBy { it.id } }
