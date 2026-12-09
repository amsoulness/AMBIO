package echo.music.iad1tya.ui.musicdesign

/** Only the two explicitly identified player slots may participate in a morph. */
enum class ArtworkMorphSlot { NONE, MINI, FULL }
class ArtworkMorphPolicy {
 private val owners=mutableMapOf<ArtworkMorphSlot,Any>()
 fun claim(slot:ArtworkMorphSlot,owner:Any):Boolean {
  if(slot==ArtworkMorphSlot.NONE)return false
  if(owners[slot]==null)owners[slot]=owner
  return owners[slot]===owner
 }
 fun release(slot:ArtworkMorphSlot,owner:Any){if(owners[slot]===owner)owners.remove(slot)}
 fun owns(slot:ArtworkMorphSlot,owner:Any)=owners[slot]===owner
 fun key(id:String)="player_morph_$id"
 fun enabled(slot:ArtworkMorphSlot,moving:Boolean,reduced:Boolean,blocked:Boolean,active:Boolean)=slot!=ArtworkMorphSlot.NONE&&moving&&!reduced&&!blocked&&(slot==ArtworkMorphSlot.FULL||active)
}
