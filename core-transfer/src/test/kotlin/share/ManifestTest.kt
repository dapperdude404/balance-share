package share
import kotlin.test.*
class ManifestTest {
 @Test fun valid() { ManifestPolicy.validate(listOf(FileOffer("photo.jpg",4,null)),4) }
 @Test fun invalid() {
  for (name in listOf("../x","a/b","a\\b",".","","a\n")) assertFails { ManifestPolicy.validate(listOf(FileOffer(name,1,null)),100) }
  assertFails { ManifestPolicy.validate(listOf(FileOffer("x",101,null)),100) }
  assertFails { ManifestPolicy.validate(listOf(FileOffer("x",-1,null)),100) }
  assertFails { ManifestPolicy.validate(listOf(FileOffer("x",1,"bad")),100) }
 }
}
