Custom Title Screen Panorama Slot
=================================

Place a complete set of 6 equirectangular-projected cubemap faces here (or
override them via a resource pack at the same path):

  panorama_0.png
  panorama_1.png
  panorama_2.png
  panorama_3.png
  panorama_4.png
  panorama_5.png

When all 6 files are present, Loser Menu automatically uses them in
LobbySceneController.FallbackBackdropRenderer. If any face is missing, it logs
a single message and falls back cleanly to the vanilla rotating panorama.
