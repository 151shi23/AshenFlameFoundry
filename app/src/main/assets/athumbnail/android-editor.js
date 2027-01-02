(() => {
 'use strict';
 const host = window.AThumbNailAndroid;
 const editor = window.CoverStudio;
 document.getElementById('android-back').onclick = () => host ? host.close() : window.history.back();
 document.getElementById('android-about').onclick = () => {
   if (host) host.about();
   else window.open('https://github.com/Goatamos-oss/AThumbNail/tree/v0.6.13', '_blank', 'noopener');
 };
 if (!host) return;

 // Stream into app-private staging before asking Android where to save. A whole 4K export never crosses the bridge as one string.
 editor.download = async (blob, name) => {
   let started = false;
   try {
     started = host.begin(editor.filename(name), blob.size);
     if (!started) return;
     for (let offset = 0; offset < blob.size; offset += 49152) {
       const bytes = new Uint8Array(await blob.slice(offset, offset + 49152).arrayBuffer());
       if (!host.chunk(btoa(String.fromCharCode(...bytes)))) throw Error('无法暂存导出文件');
     }
     if (!host.finish()) throw Error('导出文件大小不符');
   } catch (error) {
     if (started) host.abort();
     editor.app?.warn?.(error);
   }
 };
})();
