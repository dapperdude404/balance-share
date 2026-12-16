package share

data class FileOffer(val name: String, val bytes: Long, val sha256: String?)
object ManifestPolicy {
 const val MAX_FILES = 100
 const val MAX_BYTES = 20L * 1024 * 1024 * 1024
 fun validate(files: List<FileOffer>, available: Long) {
  require(files.size in 1..MAX_FILES && available >= 0)
  var total = 0L
  for (f in files) {
   require(f.name.length in 1..200 && f.name == f.name.trim() && f.name !in listOf(".", "..") && f.name.none { it == '/' || it == '\\' || Character.isISOControl(it) || Character.getType(it) == Character.FORMAT.toInt() })
   require(f.bytes in 0..MAX_BYTES && f.bytes <= MAX_BYTES-total)
   require(f.sha256 == null || f.sha256.matches(Regex("[0-9a-f]{64}")))
   total += f.bytes
  }
  require(total <= available)
 }
}
