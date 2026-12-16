import share.*
fun main() {
 fun reject(block:()->Unit) { check(runCatching(block).isFailure) }
 ManifestPolicy.validate(listOf(FileOffer("photo.jpg", 4, null)),4)
 for (n in listOf("../x", "a/b", "a\\b", ".", "", "a\n")) reject { ManifestPolicy.validate(listOf(FileOffer(n,1,null)),100) }
 reject { ManifestPolicy.validate(listOf(FileOffer("x",-1,null)),100) }
 reject { ManifestPolicy.validate(listOf(FileOffer("x",101,null)),100) }
 reject { ManifestPolicy.validate(listOf(FileOffer("x",1,"bad")),100) }
 reject { ManifestPolicy.validate(List(101){FileOffer("x",1,null)},1000) }
 reject { ManifestPolicy.validate(listOf(FileOffer("x",Long.MAX_VALUE,null)),Long.MAX_VALUE) }
 var clock=0L; val s=PairingToken { clock }; val token=s.export(); check(!s.consume(ByteArray(32))); check(s.consume(token)); check(!s.consume(token))
 val expired=PairingToken { clock }; val t=expired.export(); clock=120_000_000_000L; check(!expired.consume(t))
 println("PASS: manifest validation, traversal, limits, checksum format, token mismatch, replay and expiry")
}
