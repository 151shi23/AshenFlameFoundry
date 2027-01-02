// The upstream reference galleries are not redistributed with the Android port.
window.CoverLocal.studies = {};
window.CoverStudio.localPlate = ref => {
  const C = window.CoverStudio;
  if (!C.plateByRef[ref]) return null;
  const canvas = C.canvas(1280, 720);
  const context = canvas.getContext('2d');
  const gradient = context.createLinearGradient(0, 0, canvas.width, canvas.height);
  gradient.addColorStop(0, '#29343e');
  gradient.addColorStop(1, '#121a23');
  context.fillStyle = gradient;
  context.fillRect(0, 0, canvas.width, canvas.height);
  return canvas.toDataURL('image/png');
};
