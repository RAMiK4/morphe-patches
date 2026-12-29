# İş günlüğü arşivi

Bu dosya fork'un (`RAMiK4/morphe-patches`) `main` dalında, `CLAUDE.md` ile birlikte durur ve upstream'e giden
hiçbir dala eklenmez. `CLAUDE.md`'deki iş günlüğünden taşınan eski kayıtlar burada olduğu gibi (ayrıntılı test
geçmişi, run numaraları, kod notları) saklanır; yeni işlerin ayrıntısı da buraya yazılır. Oturumlar bu dosyayı otomatik okumaz; eski bir işe dönülürken
ilgili başlık buradan okunur. Kayıtlar en yeni üstte.

### 2026-12-28: Shorts ekran kapalıyken de oynar (upstream PR 7283 açık)

- **Kilit ekranı ve bildirim kontrolleri (b307-b311):** ses oturumu Shorts'ta zaten vardı ama bilgisi boştu, sistem boş oturumu
  göstermiyor. Oturum bilgisini güncelleyen nesne (`avbd`) Shorts için hiç yaratılmıyordu; `onResume`'da yaratılıyor. Yaratılırken
  45673165 açık olmalı: kapalıyken uygulamanın olay yolunu dinliyor, orada yalnız normal oynatıcının olayları var (b309'da `state=0`
  kaldı). 45728291 kontrolleri Shorts'ta çalıştırıyor. Başlık ve kanal adını arka plana geçerken uzantı yazıyor.
- **Resim ve süre yok:** güncelleyici bunları yalnız LOADED aşamasında yazıyor, `avci` ise akışı bu aşamadan sonra Shorts'a geçiriyor.
  Resim yolu çıkarıldı; `avba.c` kancası yalnız Shorts resminin normal oynatıcının bilgisine yazılmasını önlüyor.
- **"Sonraki" bir şey yapmıyor, "önceki" başa sarıyor:** YouTube Shorts için sonraki/önceki bildirmiyor (`actions=6`); vivo kilit
  ekranı düğmeleri yine de çiziyor. Böyle bırakıldı.
- **Son hâl:** tanı kodu (`ShortsBackgroundTrace`) çıkarıldı, `validateRlxApk` 21.51.370 ile temiz, altı commit tek commit'te
  toplandı ve `dev` `6c3deb08a` üzerine taşındı. Yalın Morphe b312 (run 52495557111) onaylandı, upstream PR 7283 açıldı.

- **b304 çalışmadı, b305 çalıştı (Android 17):** Shorts'un ayrı bir oynatıcısı var (`iil` bileşeni, kendi `ausl` ve `atge` örneği;
  aşağıdaki "aynı `ausl`" notu yanlış). `avvz.c` arka plan servisini hesap bayrağıyla kapatıyor (45840961 ya da 45879118),
  kullanıcının hesabında `false`. `atge.o` o yüzden geçişi reddediyordu. `isShortsBackgroundServiceAllowed` bunu yalnız arka planda açıyor.
- **Tanı yöntemi:** test dalına geçici pencere eklendi (kapı değerleri, oynatıcı durumu, duraklatanın yığını). `ao()` ve `ac()`
  kapıları zaten açıktı, onların kancaları çıkarıldı. Tanı kodu b306'da yok.
- **PiP'te ekran açılınca** etkinlik yalnız `onStart` alır, `onResume` almaz: arka plan durumu artık `onStart`'ta da sıfırlanıyor.
- "Autoplay in background" kapalıyken aynı Short tekrarlanıyor (beklenen). Açıkken sonraki Short'a geçiş denenmedi.

- **İstek:** upstream issue 6134. Normal video ekran kapanınca sürüyor, Shorts yalnız PiP'te oynuyor, ekran kapanınca duruyordu.
- **Neden (21.51.370):** Shorts parçası `avoo.qZ` (onStop) `ausl.aT(false, 19)` ile koşulsuz duraklatıyor, normal oynatıcının
  (`okb.c`) yaptığı arka plana geçiş çağrısını (`ausl.aY` → `atge.o`) hiç yapmıyor. Morphe'nin `isBackgroundPlaybackAllowed`
  kancası da Shorts açıkken `false` dönüyordu, geçiş zaten reddedilirdi.
- **Çözüm (`BackgroundPlaybackPatch`):** ana etkinliğin `onStop` başında, parçalardan önce, uygulama gerçekten arka plandaysa
  (`shortsInBackground`) izin verilir; `qZ` başında `aY` çağrılır, duraklatma atlanır. Normal oynatıcının parçası aynı `ausl`'ı
  kullanıyor ve önce durabiliyor, bu yüzden karar orada değil etkinlikte. Uygulamanın başka etkinliği açılınca durma eskisi gibi.
- **Otomatik geçiş:** dinleyiciler `aj` (onPause) içinde `cO` ile siliniyordu (flag 45621798 ve PiP hariç). Artık `qZ` ya da `al`
  (onResume) başında siliniyor. `ShortsAutoplayPatch` arka planı PiP gibi sayıyor ("Autoplay in background").
- **Görünürken izin `false` kalır:** `true` olursa PiP'teki "önceki" düğmesi kulaklık düğmesine dönüşüyor (`kre` case 13).
- **Android 17:** `FixMediaSessionStopPatch` etkinlik duraklarken Shorts için de servisi hazırlıyor (denenmedi).
- **Bilinmeyen:** etkinlik dururken sonraki Short'a kaydırmanın çalışıp çalışmadığı, eski sürümler (yalnız 21.51+ kancalı).
- **Test dalı:** RLX `main` Morphe 2.9.0-dev.2'de, kod dev.3'teki "media notification only in the background" commit'ine
  dayanıyor. dev.4 ile tam senkron denendi, çakıştı (yerel kuyruk, `MicroGStreamSpoofingPatch`), geri alındı; yalnız o commit eklendi.
  **Senkronda dikkat:** Morphe, MicroG jeton API'sinin beyan metnini (`API_STATEMENT`) fork'ların kullanamayacağını yazdı; kullanıcı karar verir.
- **Yerel derleme bu oturumda çalıştı:** `apt install openjdk-17-jdk-headless`, `sdkmanager` ile platform 36/37 ve build-tools 37,
  Maven Central 429 verirse Google aynası (`maven-central.storage-download.googleapis.com/maven2`) init betiğiyle.

### 2026-12-28: Shorts küçük resimlerinde süre, "Shorts duration" (b301 onaylandı)

- **İstek:** upstream issue 7046, akışlardaki Shorts'ların süresi. Upstream'de PR yoktu, issue'da teknik bilgi yok.
- **Dal `feat/shorts-duration-badge`** (tek commit, upstream `dev` `3b1726a78` üzerinde). Yeni yama `layout/feedviews/ShortsDurationPatch.kt`,
  uzantı `ShortsDurationPatch.java`, ayar `morphe_feed_shorts_duration` (Akış > Küçük resimler, varsayılan kapalı, yeniden başlatma).
- **Yer:** kartları `FeedVideoCardsPatch` buluyor. `createShortsFrame` süre alanını sıfır genişlikte veriyordu; artık rozetin genişliğini
  (`0:00`, her Shorts için aynı) veriyor, izlenme ve beğeni rozetleri buna göre yerleşiyor. Ayar kapalıyken genişlik 0, eskisiyle aynı.
- **Süre:** elemanda varsa oradan (`ElementVideoParser.findShortsDuration`), yoksa `VideoDetailsRequest` (video başına bir istek, kart 300 ms
  ekranda kalınca, bellekte 1000 video). Elemanda ne sıklıkta bulunduğu bilinmiyor. Buluttan `player` isteği robot engeline
  takıldığı için denenemedi. `music/get_queue` Shorts için süre vermiyor; geçici liste (`watch_videos`) yolu doğrulanamadı.
- **Doğrulama:** `validateRlxApk` 21.51.370 ile temiz, birim testleri geçti. Test: RLX `test/shorts-duration`, b301 (run 52298437142).
- `CaptionCustomFontTest` yerelde yalnızca UTF-8 olmayan ortamda kalıyor (`LC_ALL=C.UTF-8`). Yerel birim testi görevi `testDebugUnitTest`.
  RLX `main`'de `OnePerQualityTest` derlenmiyordu (`955710dd` `OfflineFormats.Stream`'e `audioTrack` ekledi, test güncellenmedi; CI
  birim testlerini çalıştırmadığı için görülmedi). Düzeltme: RLX dalı `fix/one-per-quality-test`.
- **Cihaz sonucu (b301):** ana sayfa, Abonelikler ve kanalın Shorts sekmesinde süre çıkıyor, 2 ve 3 sütunda rozetler çakışmıyor.
- **Sadeleştirme:** varsayılan açık, gereksiz alan/kontrol çıkarıldı, gecikmeli işlere `try/catch`, `dev` `bcde0d870` üzerine taşındı.
  RLX b302 (run 52312051655), yalın Morphe b303 (run 52312073023).
- **Sonuç:** upstream PR 7249 birleşti (2.9.0-dev.5). `OnePerQualityTest` düzeltmesi RLX PR 93 ile birleşti. RLX CI'ına birim testi eklenmedi: Morphe'nin
  CI'ı aynı testleri çalıştırıyor, RLX'e özel yalnızca iki test var. Instagram ve X testleri RLX'te çalışmaz (Piko deposunun dosya
  düzenini arıyorlar), hata sayılmaz.

### 2026-12-27: YouTube buzlu cam üst çubuk, "Glass top bar" (upstream PR 7239 birleşti, 2.9.0-dev.5)

- **İstek:** upstream issue 6922, YouTube üst çubuğunda buzlu cam bulanıklığı. Upstream'de ve RLX'te yoktu.
- **Dal `feat/frosted-top-bar`** (tek commit, `f62a113bc` üzerine). Yeni yama `layout/topbar/FrostedTopBarPatch.kt`, 21.49+.
  Ayarlar Görünüm'de: `morphe_frosted_top_bar` (kapalı), `_opacity` (75, uygulamanın kendi değeri), `_fade` (kapalı). Android 12+.
- **Temel:** bulanıklık Google'ın kendi kodu, 21.51.370'te hazır, yalnızca Ana sayfa (`FEwhat_to_watch`) için yazılmış ve
  sunucu flag'leriyle kapalı. 45849976 içerik çubuğun altından geçer, 45850330 buzlu arka plan (kanal sayfasında saydam çubuk),
  45826171 üst başlığa kalıcı tema arka planı vermez, 45851776 alta doğru solma, 45848109 ve 45851852 bulanıklık yerine düz renk.
- **21.51.370 adları:** `qji` üst çubuk denetleyicisi (`al` sayfa değişimi, `aL` arka planı kurar, `aC` kaldırır), `qhr` arka plan
  (tint alfa 191), `axjj` çizim (yarıçap 64), `neq.cZ/da` Ana sayfa sorgusu, `flc.d` pencere bulanıklığı desteği.
- **Tema yaması** 45850330 ve 45826171'i kapatıyordu: buzlu çubuk gösterilirken açık bırakılıyor
  (`FrostedTopBarPatch.isTopBarFrosted()`), öbür sayfalar eskisi gibi.
- **Solma:** alt kenar 0 değil 0.01; 0'da uygulama çubuğu kaymış sayıp bulanıklığı çizmiyor. Android 12/13'te kaynak
  `GlassBackdrop.drawWithoutSurfaceViews` ile çizilir (oynayan video yüzeyi çökertebiliyor).
- **Doğrulama:** RLX `validateRlxApk` 21.51.370 ile temiz (varsayılan yamalar). 21.49 ve 21.50 denenmedi. Görünüm yalnızca cihazda
  sınanabilir.
- **Bulut oturumunda yerel derleme:** Android SDK (`platforms;android-37.0`) ve `openjdk-17-jdk-headless` kurulunca çalışıyor;
  Maven Central 429 verirse init betiğiyle `maven-central.storage-download.googleapis.com/maven2` aynası.

### 2026-12-28 eki 6: Glass top bar, PR için temizlik (b299, b300)

- Kullanıcı b298'i onayladı. `GlassTopBarPatch`: ayrı `PageGlow` arayüzü ve ikinci `WeakHashMap` kaldırıldı, kaynak görünüm
  artık çizimin (`GlassTopBarDrawable`) kendisinde tutuluyor. Davranış aynı kalmalı. Dal yeni `dev` üzerine taşındı.
- RLX: `YandexVotApiClient` içindeki kullanılmayan `requestTranslation` ve gereksiz bir sıfırlama kaldırıldı.

### 2026-12-28 eki 5: Glass top bar, solmanın biçimi ve Yandex Live sesi (b298)

- **Solma:** 40dp'lik simetrik eğri alt ucunda ince bir duman bırakıyordu. Artık 28dp: çubuğun bitiminden 12dp yukarıda başlar,
  16dp altında biter, başta yavaş sonda hızlı düşer (7 renk durağı). Orta noktası öncekinden yaklaşık 3dp yukarıda.
- **RLX Yandex:** Live ses için sunucu oturum isterse ve hesap yoksa artık durmuyor, o video Standart sesle çalıyor
  (`retryWithStandardVoice`); ayar Live kalıyor. Giriş uyarısı yalnızca kullanıcı o videoda Live seçerse ya da Standart da
  olmazsa. Beklerken ses değiştirmek artık isteği yeniden başlatıyor.

### 2026-12-28 eki 4: Glass top bar, solmanın yeri (b296, yalın Morphe b297) ve Yandex kararı

- **Solma:** b294'te yalnızca bitiş 4dp inmişti, konu hapları yarı solmuş camın üstünde kalıyordu. Artık bütün solma 8dp aşağıda:
  çubuğun bitiminden 12dp yukarıda başlar, 28dp altında biter (yükseklik 40dp).
- **Yandex:** Morphe'nin Yandex sesi yalnızca ru/en/kk konuştuğu için her seferinde VoT dilini değiştirmek gerekiyor. RLX'in Yandex
  yaması bu yüzden yine varsayılan seçili, `vot_yandex_voice` için RLX varsayılanı yok. Varsayılan ses William.

### 2026-12-28 eki 3: Glass top bar, üçüncü cihaz testi (b293), son değişiklikler (b294, yalın Morphe b295)

- **Test:** titreme düzeldi, genel görünüm ve durum çubuğu şeridi iyi. Günlükte bu özellikten hata yok.
- **Solma:** çubuğun 20dp altına iner (önce 16dp), yükseklik 40dp, başlangıç yine çubuğun bitiminden 20dp yukarıda. Varsayılan açık.
- **RLX:** `vot_yandex_voice` varsayılanı `regular`. Morphe'de oturum bayrağı (`VOT_SESSION_ENABLED`) videolar arasında kalıcı;
  RLX `VoiceOverTranslationPatch.newVideoLoaded` içinde kapatıyor (`RLX` işaretli tek satır).

### 2026-12-28 eki 2: Glass top bar, ikinci cihaz testi (b292) ve düzeltmeler (b293)

- **Test:** çalışıyor. Kaydırırken camın arkasında hafif titreme; solma fazla aşağıda başlıyor; opaklık varsayılanı 30 olsun.
  Üst çubuk kayınca durum çubuğunun cam şerit kalması uygulamanın kendi davranışı, kalıyor.
- **Titreme (neden kesin değil):** uygulamanın bulanıklığı (`axjj`, 45921666 ile ayrı iş parçacığında `axjl`) artık çizilmiyor.
  `GlassTopBarDrawable` akışı kendi `RenderNode`'una `GlassBackdrop.drawLive` ile, akışla aynı karede ve video yüzeyleri olmadan
  kaydediyor; kaydırmada ve kaynak değişince yeniden çiziliyor. Kaynak görünüm `qhr` yapıcısının ikinci `View` parametresi.
- **Solma:** 36dp yüksek, 16dp'si çubuğun altında; yani çubuğun bitiminden 20dp yukarıda başlıyor.
- **RLX Yandex VoT:** varsayılan seçimden çıkarıldı (`default = false`), RLX varsayılanları silindi, Morphe'nin
  *Voice over translation* ekranı olduğu gibi kalıyor. Eski `morphe_yandex_vot_*` ayarları Morphe'ninkine taşınmıyor.
- **Doğrulama:** `validateRlxApk` 21.51.370 ile temiz. Görünüm ve titreme yalnızca cihazda sınanabilir.

### 2026-12-28 eki: Glass top bar, ilk cihaz testi (b291) ve düzeltmeler (b292)

- **Test:** çökme yok, Müzik vb. konu çiplerinde de çalışıyor. İstekler: opaklık 75 fazla, 0 iyi; ad öbür Glass ayarları gibi;
  varsayılan açık; "Fade out" camı yok ediyor.
- **Ad ve ayarlar:** yama `Glass top bar` (`GlassTopBarPatch`), `morphe_top_bar_glass` (açık), `_opacity` (0), `_fade` (kapalı).
- **Solma:** uygulamanın maskesi (45851776) çubuğun tamamına yayılıyordu. Artık arka plan görünümü çubuğun 32dp altına uzatılıyor
  (`qhr.u()` içindeki `Math.max(getBottom)`) ve yalnızca bu bölüm soluyor. 45851776 ve 45890676 kapatılıyor.
- **Interface ambient colors:** `PageAmbientColors` parıltıyı bulanıklığın üstüne çiziyordu, cam kayboluyordu. `GlassTopBarDrawable`
  sırası: sayfa rengi, parıltı, bulanıklık ve renk, opaklık kadar parıltı.
- **RLX'e Morphe dev birleştirmesi (yalnızca test dalı):** `MicroGStreamSpoofingPatch` RLX hâliyle (Morphe API'si ve beyanı yok);
  Local Queue düğmelerinde Morphe'nin yeni davranışı alındı, RLX `UnusedLocalQueue` artık gereksiz, asıl eşitlemede silinebilir.
- **Doğrulama:** `validateRlxApk` 21.51.370 ile temiz. Görünüm yalnızca cihazda sınanabilir.

### 2026-12-25: YouTube Music Abonelikler sekmesi (upstream PR 7098 ve geri tuşu PR 7097 birleşti, 2.9.0-dev.1)

- **İstek:** YouTube'daki gibi Abonelikler sekmesi: abone olunan sanatçı ve kanalların paylaştıkları tek yerde, doğru
  biçimde yeniden eskiye, ne zaman paylaşıldığıyla. Testler RLX üzerinde, Amoled varyantla.
- **Dal `feat/music-subscriptions-feed`** (tek commit). Ayar `morphe_music_show_navigation_bar_subscriptions_button`
  (varsayılan kapalı, RLX'te `rlx/defaults.json` ile açık). `subscriptionsFeedPatch` ayrı iç yama, `navigationBarPatch` ona bağlı.
- **Sayfa:** sunucuda olmayan `FEmusic_morphe_subscriptions` kimliği. İstemcinin gönderme metodunun başında (9.51.51: `xao.h`)
  `SubscriptionsFeedPatch.getPage` yanıtı kendisi üretiyor (`music_page.proto`), sayfayı uygulama normal sayfa gibi çiziyor.
- **Veri:** abonelik listesi uygulamanın kendi oturumuyla `FEmusic_library_corpus_artists` (kanal kimlikleri 48687626 → 2, devamı
  52047593 → 1). Videolar RSS `playlist_id=UULF<ana kanal>` (404 = video yok), albüm/EP/single WEB_REMIX sanatçı sayfası,
  tarihleri RSS `playlist_id=OLAK5uy_...` (`published` ve açıklamadaki "Released on"). Sanatçı sayfası yanıtların yarısından
  fazlasında albüm raflarını göndermiyor: en çok 4 deneme, eldekilerle birleştirme.
- **Doğrulama:** birim testleri; 14 gerçek kanalla canlı deneme (ilk açılış 3,9 sn, sonrakiler önbellekten); üretilen sayfa
  uygulamanın şemasıyla çözüldü; RLX `validateRlxApk` 9.51.51 ile temiz. Oturum açık yanıtlar ve görünüm yalnızca cihazda
  sınanabilir.
- **Test:** yt-music-morphe run 51766769849 (b85, publish kapalı). RLX dalını Amoled derlemek için iş akışını değiştirmek
  gerekmiyor: `morphe=RAMiK4/rlx-patches@<dal>`.
- **Cihaz testi (b85):** sekme çalışıyor, sıralama ve tarihler doğru. İki sorun: yalnızca videolar vardı, menü yalnızca basılı
  tutunca açılıyordu. Neden: çok abonelikte (300 denendi) albüm tarihleri bütün videolardan sonra istendiği için 12 sn'lik
  bekleme bitince listede hiç albüm olmuyordu, yarım kalan yükleme de kaydedilmiyordu.
- **Düzeltme:** sanatçı başına sayfa + video + en yeni albüm/single birlikte; eski albümler yalnızca akışın gittiği tarihe kadar;
  aşamalarda kayıt; açılışta arka planda hazırlık (en çok saatte bir); 24 iş parçacığı, 300 kayıt. Satıra `menuStyle` (alan 13) = 2
  üç nokta düğmesi. Eksik sanatçı yanıtı kesin tanınıyor: "Top songs" ve benzer sanatçılar rafı da yoksa eksiktir (8 denemeye
  kadar yalnız bunlar yeniden istenir). 300 kanalla: 3. sn'de 17, 15. sn'de 83 albüm/single, ikinci açılış 1 sn.
- **Test:** run 51785840895 (b87). Cihazda onaylandı: videolar ve albümler birlikte görünüyor (ilk açılış biraz sürüyor).
- **Yeni istekler:** filtre (tümü / albüm ve single / video), albüm menüsündeki "Karışık oynat" için simge, sekme
  Kitaplık'ın solunda, YouTube'dakinden farklı sekme simgesi.
- **Filtre:** bölüm listesinin başlığında uygulamanın çip çubuğu (`ChipCloudRenderer`, seçim davranışı 4 = hep biri seçili).
  Çipe dokununca uygulama 120837120 ile sayfanın satırlarını yeniden ister; bu istek `getPage` kancasından değil, istemcinin geri
  çağrılı metodundan (9.51.51: `xao.d`) geçer. `loadFilter` kendi devam belirtecini (`morphe_subscriptions_<filtre>`) tanıyınca
  isteği göndermeden satırları kendisi verir (`deliverRows`: önce `wzf.b`, sonra `aaql.kd`). Yanıtta başlık olmamalı, çubuk
  seçimini kendisi tutar. Seçim `morphe_music_subscriptions_filter` ayarında kalır, yenilenen sayfa onunla açılır. Sınırlar:
  tümü 300, albüm 150 (her birinin tarihi bir istek), video 300 kayıt.
- **Simgeler:** `MUSIC_SHUFFLE` uygulamanın simge tablosunda yok, `SHUFFLE` var. Sekme simgesi kendi çizimimiz
  (`musicnavigationbar/drawable`, seçiliyken dolu): sekme oluşturulurken ve uygulama seçili simgeleri yazarken konur.
- **Doğrulama:** birim testleri; 300 kanalla canlı deneme (18 sn; 300 / 150 / 300 kayıt); sayfa ve filtre yanıtları uygulamanın
  şemasıyla çözüldü; `validateRlxApk` 9.51.51 ile temiz. Diğer desteklenen sürümler denenmedi (APK yok).
- **Test:** run 51796886660 (b88).
- **b88 sonucu:** simgeler onaylandı. Hata: çipe dokununca liste, aşağı çekip yenileyene kadar boş kalıyordu. Neden: `aeun.I`
  dinleyicisini `directExecutor` ile ekliyor, `deliverRows` arka planda çağrıldığı için arayüz kodu yanlış iş parçacığında hata
  veriyordu. Artık `Utils.runOnMainThread` ile veriliyor (her zaman sıraya konur, liste çizilirken doğrudan çağrılmaz).
- **Açılış ve sayfalama (b90):** kayıtlı akış varsa sayfa beklemeden açılır, güncelleme arkada sürer; yalnız ilk açılışta en çok
  6 sn beklenir. Aralık son 92 gün, en az 50 kayıt. Satırlar 50'şer: `RowsRequest` belirteci
  `morphe_subscriptions:<FILTER|REFRESH|NEXT>:<filtre>:<son satırın zamanı>:<kimliği>`. Bölüm listesinin 2. alanında
  NextContinuationData (52047593: 1 belirteç, 7 önceden yükle, 8 hemen, 9 en çok N satır kalınca) ve ReloadContinuationData
  (60487319, aşağı çekme). Güncelleme bitince ilk 50 kaydın kimlikleri değiştiyse liste kendisi yenilenir
  (`RowsReader.patch_refreshList` → 9.51.51: `aetz` → `aeun.Q`); liste, ilk NEXT isteğiyle tanınır.
- **Nokta (b90):** `NewEntriesDot`, simgenin ön planında 7dp. En yeni 20 kayıttan biri son bakıştaki ilk 50 kaydın
  (`morphe_music_subscriptions_seen_entries`, dışa aktarılmaz) içinde değilse görünür; sekme seçilince silinir. Akış saatte en
  çok bir kez, uygulamanın herhangi bir sayfa isteğiyle arkada güncellenir.
- **Geri tuşu (b90, ayrı commit):** ayar `morphe_music_back_opens_home` (Morphe'de kapalı, RLX'te açık). 9.51.51: `gdn.v` geri
  çağrısını yalnız sekmede açık alt sayfa varken etkinleştiriyor. Ana sayfa seçili değilken de etkin kalır; `gdh.b` kökteyse
  (`jqf.m`) Ana sayfa sekmesine tıklar. Seçili sekme `hmd.g` ile izlenir. Ana sayfa düğmesi gizliyse davranış değişmez.
- **Doğrulama:** 17 birim testi; 300 kanalla canlı deneme (ilk yükleme 12 sn, sonraki güncelleme 1 sn; 849 kayıt, 17 sayfa);
  `validateRlxApk` 9.51.51 ile temiz, kancalar DEX'te kontrol edildi. Cihazda denenmedi.
- **Test:** run 51806625673 (b90).
- **b90 sonucu:** filtre, açılış ve nokta onaylandı. Geri tuşu Keşfet, Samples, Abonelikler ve Kitaplık'ta hiçbir şey yapmadı:
  `hideNavigationButton` sekmenin kendisini (`agfw`) alıyor, kod ise üst görünümüne tıklıyordu.
- **b91:** geri tuşu sekmenin kendisine tıklar (`onBack`). Ana sayfada ilk geri uyarı gösterir, 3 sn içindeki ikincisi çıkar;
  Ana sayfaya geri tuşuyla gelindiyse tek geri yeter. Uygulama arkadan dönünce sıfırlanır (`hasWindowFocus`). Abonelikler her
  uygulama açılışında albüm ve single'larla başlar, seçim yalnız uygulama kapanana kadar tutulur (ayar kaldırıldı). Nokta her
  zaman tüm içeriğe bakar. Satırlar 20'şer yüklenir. Run 51828090064, cihazda onaylandı.
- **PR'lar:** geri tuşu 7097 (`feat/music-back-opens-home`), Abonelikler 7098 (`feat/music-subscriptions-tab`). Yalın Morphe
  derlemeleri run 51831345739 ve 51831328574, ikisi de cihazda onaylandı. Açıldıktan sonra kullanılmayan bir import silindi.

## 2026-12-22 tarihinde taşınan kayıtlar

Kayıtlar olduğu gibi taşındı; başlıklardaki "açık" / "PR hazır" ifadeleri eski olabilir. Upstream `dev`
(`eec12818f`) geçmişine göre birleşenler: 6733, 6558, 6478, 6479, 6402, 6376, 6338, 6102, 6076, "Glass thumbnail
badges" (6239) ve "Restore Samples tab" (6755). 6834 henüz birleşmemişti.

### 2026-12-21: Watch page ambient colors (upstream PR 6834 açık)

- **İstek:** Interface ambient colors izleme sayfasına da gelsin. Upstream'de izleme sayfası için başka katkıcının "Enhanced Ambient
  mode"u (`AmbientLightController`, videodan canlı ışık) zaten var; kullanıcı **statik yumuşak ışık** seçti.
- **Dal `claude/peaceful-davinci-vs1593`** (`8039a33a6`, tek commit, upstream `dev` `c1f244e7c`). Ayrı ayar yok,
  `morphe_interface_ambient_colors` kapsamı genişledi (açıklama güncellendi). `PageAmbientColors`'ta `Page.WATCH`: kök
  `video_metadata_layout` (21.50 `NextGenWatchLayout`; oynatıcı `watch_player`, paneller ayrı `engagement_panel_wrapper`'da, YouTube'un
  ambient'i `watch_player_background`). Işık oynatıcının altından başlıyor (`glowOrigin`), sayfaya opak sayfa rengi dolgusu
  (arkadaki sayfa görünmesin). Renk: `i.ytimg.com/vi/<id>/mqdefault.jpg` (inSampleSize 4) + `AmbientColorMath.pageColors`, video başına
  önbellek. `PlayerType` MAXIMIZED/FULLSCREEN'de izleme sayfası "geçerli" sayfa, çıkınca arkadaki sayfa (izleme sayfasındayken gelen
  browse id, ör. kanal, oraya yazılıyor). Enhanced izleme sayfasını aydınlatıyorsa (`AmbientLightController.lightsWatchPage`) devre dışı.
  Yerel javac temiz. Test: yt-morphe run 50831573803 (publish kapalı, `test-build`).
- **İlk test (b265):** Enhanced açıkken ışığımız çekiliyor (tasarım gereği); Enhanced kapatınca kapak renkleri çalıştı. Sorunlar:
  YouTube'un normal ambient'i açıkken ışıkla üst üste binip "kesik" görünüyor; oynatıcının üstündeki durum çubuğu siyah kalıyor.
- **Kullanıcı isteği → `4aa1e6870`:** ayrı ayar `morphe_watch_page_ambient_colors` ("Watch page ambient colors", Interface ambient
  colors'ın hemen altı, varsayılan kapalı). Enhanced ile karşılıklı dışlama (`EnhancedAmbientModeAvailability` /
  `parentNot(ENHANCED_AMBIENT_MODE)`); açıkken YouTube ambient'i `disableAmbientMode` bayrağıyla kapanıyor (Disable ambient mode da
  kullanılamaz); ikisi kapalıysa normal ambient çalışmaya devam. `PageAmbientColors`'ta `PAGES_ENABLED`/`WATCH_ENABLED` ayrımı;
  durum çubuğu için `AbovePlayerLight` (decor overlay, oynatıcının üstü). `9875a14da` geçici tanı (`probeWatchPage`, 3 sn sonra
  izleme sayfası görünüm/arka plan dökümü): PR öncesi silinecek. Test: yt-morphe run 50852126435.
- **b266 testi:** genel iyi, durum çubuğu renkli; tanı dökümünde koyu şerit yok. Yeni istek → `c99cf1fac` (tanı silindi):
  oynatıcı menüsündeki Ambient mode anahtarı yine çalışsın: `AmbientModeToggleFingerprint` kancası `PageAmbientColors.
  setAmbientModeToggle`'ı da çağırıyor; anahtar açıkken (ve Disable ambient mode kapalı, pil tasarrufu kısıtlamıyorsa)
  YouTube ambient'i, kapalıyken bizim ışığımız. YouTube ambient'ini kapatma kaldırıldı (`AmbientModePatch.java` upstream hâli).
  Ayarlar: availability dışlaması kaldırıldı, ikisi de seçilebilir; `WatchPageLightSwitchPreference` (iki anahtarın tag'i)
  biri açılınca diğerini `save(false)` ile kapatıyor. Test: yt-morphe run 50866780663 (b267).
- **b267 onaylandı** (her şey çalışıyor). PR dalı **`feat/watch-page-ambient-colors`** (`034d37bf9`, tek commit, upstream
  `dev` `eec12818f`, tanı kodu yok, ayar varsayılan kapalı). Kullanıcı upstream PR 6834'ü açtı.

### 2026-12-19: YT Music Samples sekmesini geri getirme, RLX'ten Morphe'ye (PR hazır, test bekliyor)

- **Kaynak:** rlx-patches `d48dd9d0` "Restore Samples tab" (RLX'te ayrı yama, varsayılan açık; Morphe issue 5583 "not planned"
  kapanmıştı). Kullanıcı Morphe'ye PR istedi.
- **Morphe hâli (dal `feat/music-restore-samples-tab`, `e9bbcc8ed`, upstream `dev` `f66e2bb00`):** ayrı yama değil, Navigation bar
  yamasında "Restore Samples tab" (`morphe_music_restore_navigation_bar_samples_tab`, Buttons, Show Downloads button'ın üstü, varsayılan
  kapalı, Hide Samples button açıkken kullanılamaz). Düğme mevcut fabrikayla Home'dan sonra; uç nokta `guide_response.proto`
  `ReelWatchEndpoint` ile kuruluyor (alan 12 sequenceProvider, 15 inputType, 39/50 eklendi), düğme `parseWithRegistry` ile
  (YouTube yamasındaki gibi, yamalamada `parseByteArrayWithRegistryMethodRef` + `GET_GENERATED_REGISTRY`) ayrıştırılıyor.
  RLX'teki yansıma yok. Yerel javac (protoc 29.3 ile üretilen lite proto'lar) temiz.
- **İlk test (run 50547184641) açılışta çöktü:** VerifyError, `parseWithRegistry`'de registry `v0`'a yazılmıştı; d8 `return null`
  gövdesinde parametre yazmacını kullandığı için metotta fazladan yazmaç yok, `v0` = `p0` (mesaj). Ders: stub metotlara
  yamalamada kod eklerken yerel yazmaç varsayma; değeri parametre olarak geçir (YouTube yamasındaki gibi registry 3. parametre +
  ayrı `getGeneratedRegistry()` stub'ı). Commit amend edildi (PR açılmamıştı).
- **Test:** yt-music-morphe run 50549326457 (`official_only`, publish kapalı, `test-build`). Kullanıcı 9.50.51'de onayladı (sekme açılıyor).
  Kullanıcı isteğiyle ad "Show Samples button" → "Restore Samples tab" (kaldırılmış özelliği geri getiriyor), ayar Hide Samples
  button'ın altına; commit amend (`2fba18c75`), test run 50556473399 başarılı. PR bağlantısı verildi (test kutusu işaretsiz,
  "Tested on 9.50.51" satırı); açılınca numara buraya yazılır.
  Kullanıcı isteğiyle ayar Show Downloads button'ın üstüne taşındı (`e9bbcc8ed`, test gerekmedi); PR'ı kullanıcı açacak. PR bağlantısı kullanıcıya verildi
  (test kutusu işaretsiz); test onayından sonra açılacak, numara buraya yazılır. Morphe'de birleşince RLX yaması silinir.

### 2026-12-19: YT Music oynatıcıda izlenme hapı ile beğeni hapı titriyor ve RTL'de görünmüyor (6402'nin düzeltmesi, upstream PR 6733 açık)

- **Bildirim:** "İzlenme sayısı" açıkken iki hap hızla yer değiştiriyor; yana kaydırınca duruyor, menüde ve parça değişince başlıyor.
- **Neden:** Litho eylem çubuğunu yeniden bağlarken düğmeler bir an tıklanamaz, `findItemsHost` listeyi bulamıyor; hap kaldırılıp
  yeniden ekleniyor, düğmeler her düzende gidip geliyordu. Düzeltme: hap, listesi eylem çubuğundan çıkana kadar kalıyor.
- **Denenen ama işe yaramayan:** Litho RecyclerSpec onMount'una (`fod.L`, `setPaddingRelative` + "RecyclerView not found, it should not
  be removed from SwipeRefreshLayout") dolgu kancası; probe logunda hiç tetiklenmedi, PR'a alınmadı (test dalı `claude/serene-darwin-xqxp58`
  probe'lu geçmiş). Litho dolguyu her parçada bir kez sıfırlıyor, `onGlobalLayout` çizimden önce geri veriyor (görünür sorun yok).
- **Sağdan sola (Arapça) hap hiç görünmüyordu:** `computeHorizontalScrollOffset` hep soldan sayıyor (RTL'de baştayken en büyük), ölçüm
  hiç yapılmıyordu. RTL'de `range - (genişlik - dolgular) - offset` (LLM `ScrollbarHelper` formülü, ilk düğme dizilmişken tam, ±1).
  `getChildAt(0)` RTL'de de ilk düğme (LLM çocukları konum sırasıyla tutuyor). Stub'a `computeHorizontalScrollRange` eklendi.
- **Kullanıcı ikisini de onayladı** (run 50486188809, 50529209028). **PR dalı `fix/music-player-view-count-flicker`** (`5f63a9271`,
  tek commit, upstream `dev` `1ff54a52c`). **Upstream PR 6733** açıldı; bakımcı incelemesi bekleniyor.
  Dala bakımcı push ederse yerel commit'ten önce `origin`'den çekilir, force-push yapılmaz.
- **Yerel Java kontrolü:** çekirdek sınıflar için `morphe-extensions-library` aar'ının `classes.jar`'ı classpath'e, `-Xmaxerrs 100000`
  (yoksa javac 100 hatada durup değişen dosyaya bakmıyor).

### 2026-12-16: Shorts oynatıcıda izlenme sayısı (upstream PR 6558 açık)

- **İstek:** Shorts oynatıcıda beğeni düğmesinin hemen üstünde, içi boş play ikonu ve altında K/M kısaltmalı izlenme sayısı;
  ikon diğer düğme ikonlarıyla uyumlu, ayar varsayılan açık.
- **Dal `claude/laughing-dirac-pu704a`** (`9fc796540`, tek commit, upstream `dev` `2b09d0ec6`; 6376, 6402, 6478, 6479 orada birleşmiş).
  Ayrı yama değil, "Shorts action buttons" sütununa (Clear Screen/İndir düğmelerinin altı, beğeninin üstü) eklenen hücre; ayar
  `morphe_shorts_view_count` (Shorts oynatıcı ekranı, varsayılan açık). Sayı `VideoDetailsRequest` (`/player` `videoDetails.viewCount`),
  biçim `ReturnYouTubeDislike.formatLikeCount`. İkon çizilmiş (24 ızgarada 2 birim çizgili, yuvarlak köşeli üçgen). Etiket gizleme
  açıkken de sayı gösteriliyor.
- **Overlay–Short eşleşmesi:** her sayfanın overlay'i ayrı; bir overlay tam görünürken yüklenen Short onun sayılıyor (aynı Short başka,
  hâlâ bağlı bir overlay'e ait değilse); eylem düğmeleri (kimlik + açıklama) değişince eşleşme siliniyor, hücre yalnız ikonla bekliyor.
  İstek başarısızsa hücre gizleniyor. Test: yt-morphe run 49801508494 (`morphe=...@claude/laughing-dirac-pu704a`, publish kapalı).
- **Kullanıcı testi (run 49801508494):** genel olarak sorunsuz, log temiz (istek hatası yok). İkon kalp ve yorum ikonlarından küçüktü:
  üçgen 24 ızgarada 7.5–20.5 × 4.5–19.5'ten 6–21 × 3.5–20.5'e büyütüldü (`8e62af787`). Test: run 49857517213.
- **Kullanıcı ikon boyutunu onayladı.** PR dalı `feat/shorts-view-count` (`0c30f208f`, başlık "Show the view count of Shorts", açıklama sade, tek commit, upstream `dev` `806bfade6`);
  temizlikte değişiklik gerekmedi (debug logu eklenmedi). PR dalıyla test: run 49862628510 başarılı. Eklerli (mod) test derlemesi
  yapılamadı: yt-morphe'de mod derlemesi RLX Patches deposundan, `morphe` girdisi yalnız resmi yamalar. PR bağlantısı verildi;
  açılınca numara buraya yazılır. Dala bakımcı push ederse yerel commit'ten önce `origin`'den çekilir.
- **Upstream PR 6558** açıldı (dal `feat/shorts-view-count`, `0c30f208f`); bakımcı incelemesi bekleniyor. Açıklama ders: kullanıcı
  çok sade metni amatörce buldu; amaçla başlayan giriş + incelemeye yarayan birkaç teknik madde (ikon/ızgara gibi ayrıntı yok).

### 2026-12-15: Shorts ambient mode sekme değişince kalıyor, yorumlarda kayıyor (issue 6461, upstream PR 6478 ve 6479 birleşti)

- **Bildirim:** issue 6461 (Shorts'tan başka sekmeye geçince ışık kalıyor; Ana sayfada durum çubuğu ve çip satırı mavi) +
  kullanıcının bulgusu: Shorts yorumları açıkken video küçülüyor, ışık yorum panelinin arka planına taşıyor, sürüklerken eski
  konumla çiziliyor. Log'da ambient satırı yok; `ShortsPlayerState` false sekme değiştikten epey sonra geliyor.
- **Düzeltme (dal `claude/youthful-fermat-8ka392`, `a2800ed7d`, upstream `dev` `59dbd8aba`):** SHORTS dışı sekmeye geçince
  `setOpen(false)` (SHORTS'a dönünce, oynatıcı hâlâ açıksa yeniden açılıyor); ışık yalnız video tam boyunda görünürken
  (`videoShown`: bağlı, gösteriliyor, yüksekliği tam yüksekliğin %90'ı+); panel kapanınca ışık yeniden soluyor. Video her
  kaydığında tüm sarılı görünümler yeniden çiziliyor (eskiden yalnız çubuk oranı varken). `getWindowRect` ata ölçeklerini hesaba katıyor.
  Test: yt-morphe run 49508033200 (publish kapalı, `test-build`). Kullanıcı: yorumlardaki kayma düzeldi.
- **Kalan:** Shorts'tan Ana sayfaya dönünce durum çubuğu, çipler ve kart araları parlıyor, logolu satır siyah (2026-12-12'deki açık
  "ana sayfa bandı" ile aynı görünüyor, Interface ambient colors). Log'da Shorts kapanması artık hemen geliyor. Teşhis için ayrı
  `test: Top bar probe` commit'i (`2270a0654`, TopBarProbe + `Shorts ambient setOpen` logu; PR'dan önce çıkarılır),
  test run 49512659712.
- **Probe sonucu:** şerit anında `toolbar_container`'ın drawable alanları (`h`, `i`; collapsing toolbar content/status bar scrim)
  Shorts'un `ScrimLight`'larıyla sarılı, `h` alfa 1. `hideStatusBarScrims` sayfa rengindeki scrim'i `setAlpha(0)` ile gizliyordu;
  uygulama scrim'i soldururken alfayı yeniden ayarlıyor (kaydırınca da, 12-12'deki "aşağı kaydırıp dönünce" bandı), yeniden kontrolde
  `Color.alpha(getColor())` alfa ile çarpıldığı için 255 değil, gizlenmiyordu. Düzeltme (`1d41fe9f1`): taban renk alfa 255'e
  geçici çekilerek okunuyor, scrim `setColor(TRANSPARENT)` ile gizleniyor (alfa ayarı artık geri getiremiyor). Test run 49519117629.
  Gri kart gövdeleri (metadata altı) ayrı: upstream RenderNext (`8c62f4886`) şüphesi, bu işle ilgisiz.
- **Kullanıcı onayı** (run 49519117629): şerit ve yorum kayması düzeldi, log'da scrim alanları saydam. **İki PR dalı** (probe yok,
  upstream `dev` `a3fedf4ee`): `fix/shorts-ambient-mode-tab-switch` (`6353332f9`, Closes 6461) ve
  `fix/interface-ambient-colors-top-bar-scrim` (`9f45101f7`). **Upstream PR 6478** (Shorts, dal `fix/shorts-ambient-mode-tab-switch`) ve **6479** (üst çubuk
  scrim'i, dal `fix/interface-ambient-colors-top-bar-scrim`) açıldı; bakımcı incelemesi bekleniyor. Dallara bakımcı push ederse
  yerel commit'ten önce `origin`'den çekilir. Test dalı `claude/youthful-fermat-8ka392` probe'lu geçmiş olarak duruyor.

### 2026-12-13: YouTube Music oynatıcıda izlenme sayısı (upstream PR 6402 birleşti)

- **İstek:** oynatıcı aksiyon çubuğunda, beğeni düğmesinden önce, sol kenarda play ikonlu izlenme sayısı.
- **Dal `claude/relaxed-carson-lc5dak`** (`bfedbc3fb`, tek commit, upstream `dev` `cd870bc64`). Yeni yama "Player view count",
  ayar `morphe_music_player_view_count` (Player ekranı, varsayılan kapalı, yeniden başlatma).
- **Yöntem:** sayı WEB_REMIX `/player` `videoDetails.viewCount` (TrackArtwork gibi), `musicVideoIdHook` ile. `watch_while_layout`
  (ve 9.39+ `watch_while_layout_player`) içinde `video_action_bar`'ın yanına gizli `PlayerViewCountView`; çubuğa başlangıç
  padding'i verip overlay'de hap çiziyor, hap ilk düğmenin (kaydırılmamışken ölçülen) eski yerinde ve yüksekliğinde. Hap sabit, kaymıyor.
- **Test:** yt-music-morphe run 49152460348 (`official_only`, publish kapalı, `test-build`; ilk deneme Maven 429, yeniden çalıştırıldı).
  Kullanıcı çalıştığını onayladı (izlenme geliyor, hap uyumlu).
- **2. tur (`6624cf868`):** ikon akış izlenme rozetindekiyle aynı (çizgi üçgen, yuvarlak köşe). Sabit hapın arkasından kaydırılan
  düğmeler metnin bittiği yerden görünüyordu: dolgu artık `video_action_bar` yerine öğe listesine (`RecyclerView`,
  `clipToPadding=false`) veriliyor, hap kaydırma konumuyla (`computeHorizontalScrollOffset`) çiziliyor, düğmelerle kayıyor.
  Liste `RecyclerView` değilse hap çizilmez (doğrulanmadı). Test: run 49155816455, onay bekleniyor.
  Kullanıcının verdiği log YouTube'dan (YT Music değil).
- **3. tur (`463176191`):** kullanıcı kaymayı onayladı; iki sorun: açılışta hap solda ekran dışında (padding eklenince liste
  düğmeleri yerinde tutuyor) ve beğeniden sonra hap beğeni düğmesinin üstüne geliyor (yeniden çizimde iç tıklanabilir parça ölçülüyordu).
  Düzeltme: liste baştayken padding eklenince `scrollBy` ile başa kaydırılıyor; ilk öğenin tüm tıklanabilir parçalarının birleşimi
  ölçülüyor, liste boyutu değişmedikçe bir kez. Test derlemesi Actions'ta takıldı: önce Maven 429, sonra Morphe CLI v2.7.0
  release asset indirmesi HTTP 618 (yalnız o dosya bozuk). Geçici çözüm: yt-music-morphe `claude/relaxed-carson-lc5dak` dalında
  `release.yml` indirme başarısızsa CLI'yi etiketten `shadowJar` ile derliyor (main değişmedi); bu daldan dispatch:
  run 49165993585 başarılı, `test-build`.
- **Kullanıcı onayı (3. tur):** açılışta hap yerinde, kaydırınca dışarı çıkıyor, beğenide yerinde kalıyor. **Açık sorun:** parça
  değişince bir anlığına (ms) beğeni hapı listenin en başına (hapın yerine) dönüp sonra hapın sonrasına geçiyor. Olası neden: Litho
  yeni parçada listeyi yeniden bağlarken padding'i sıfırlıyor, `onGlobalLayout` padding'i bir kare sonra geri veriyor. Çözüm adayı:
  `OnPreDrawListener` ile çizimden önce padding'i yeniden uygulamak (ve o kareyi atlamak), ya da `View.OnLayoutChangeListener`.
  Kullanıcı yeni sohbette YT Music logunu ekleyecek. Sonra: PR temizliği (`printDebug`'lar), `feat/` PR dalı, upstream PR.
  yt-music-morphe CLI yedek adımı yalnız çalışma dalında; `main`'e alınıp alınmayacağı kullanıcıya soruldu (yanıt yok).
- **4. tur (`747c22898`):** neden: parça değişince Litho padding'i sıfırlayıp düğmeleri hapsız dizdikten sonra `onGlobalLayout` padding'i
  geri veriyordu, liste düğmeleri yerinde tutuyor, `post(scrollToStart)` bir kare sonra kaydırıyordu (arada beğeni hapın yerinde).
  Düzeltme: padding eklenince/çıkınca liste baştaysa çocuklar aynı karede `offsetLeftAndRight` ile kaydırılıyor (sonraki
  layout onların yerinden diziyor), `scrollToStart` kalktı. (`ItemDecoration` denenemez: RecyclerView metotları obfuscated.)
  Test: run 49174613649; kullanıcı kaymanın gittiğini onayladı. CLI yedek adımı: kullanıcı kararı şimdilik `main`'e alınmıyor
  (ileride derleme sorunları artarsa yeniden düşünülür).
- **5. tur (`a72d8abff`):** sayısı önbellekte olmayan parçaya geçince hap kaldırılıyor (düğmeler sola), sayı gelince geri ekleniyordu.
  Düzeltme: yüklenirken önceki hap genişliğiyle, yalnız ikonla kalıyor; istek başarısızsa kaldırılıyor. Test: run 49180087437,
  kullanıcı onayladı (kayma yok).
- **PR dalı `feat/music-player-view-count`** (`75f959c73`, tek commit, upstream `dev` `cd870bc64`); temizlikte değişiklik gerekmedi
  (kalan loglar hata yolları ve sayı geldi bilgisi). Upstream'de ilgili issue yok (şablon yeni özellik için issue istiyor; bakımcı
  sorabilir). PR bağlantısı kullanıcıya verildi; açılınca numara buraya yazılır.
- **9.50.51 testi (PR'dan önce, desteklenen en yeni sürüm):** PR dalıyla yt-music-morphe run 49191968129 (`source`'ta artık
  9.50.51; önceki testler 9.49.51), kullanıcı onayladı. İstekle ayar varsayılan açık, play ikonu diğer düğme ikonları
  kadar (17dp, çizgi 2dp, boşluk 8dp); PR dalı commit'i yeniden yazıldı (`468169ac1`, PR henüz açılmamıştı).
  Test: run 49194975362, ikon onaylandı; PR bağlantısı (açıklama "on by default") verildi.
- **Hap boşlukları (diğer haplara yakın):** kenar 12→16dp, ikon-metin 8→12dp, ikon 17→18dp (`8193ca967`, PR dalı yeniden yazıldı).
  Test: run 49198401790, kullanıcı onayladı. **Upstream PR 6402** açıldı (dal `feat/music-player-view-count`, `8193ca967`);
  bakımcı incelemesi bekleniyor. Dala bakımcı push ederse yerel commit'ten önce `origin`'den çekilir, force-push yapılmaz.

### 2026-12-13: Shorts durum çubuğu üst karartmayla kaynaşmıyor (issue 6318, upstream PR 6376 birleşti)

- **Bildirim:** issue 6318 kullanıcısı PR 6338'den sonra da sorunun sürdüğünü söyledi (ekran görüntüsü + log, 1080x2414,
  durum çubuğu 121 px, eski hedef düzeni: video üst çubuğun altında, y=226).
- **Ölçüm:** durum çubuğu degradesi 121'de bitiyor (6338'siz eski derleme gibi; log üçüncü taraf/fork eklentili bir derlemeden).
  Ama üst çubuk ayrıca kararıyor: Shorts'un üst karartması `reel_scrim_top` (`reel_player_overlay_scrims`, #99000000→saydam,
  120dp, centerY 0.3; dikey türü `reel_scrim_vertical_top` #4C000000 64dp) pencere tepesinden başlıyor; durum çubuğundaki kısmını
  `StatusBarLight` (decor overlay, opak) örtüyor. Üst çubuk ölçümleri bu modelle örtüşüyor. 6338 olsa da sınırda sıçrama kalıyor.
- **Düzeltme (dal `claude/clever-tesla-ped5hl`, `0650e95a8`, upstream `dev` `1aa80510b` üzerinde):** `StatusBarLight` parıltıdan sonra
  pencere tepesini kaplayan görünür üst karartmayı (konumunda, ata alfa çarpımıyla) durum çubuğuna yeniden çiziyor; karartma tick'te
  bulunuyor, preDraw'da kayma/alfa değişince durum çubuğu yeniden çiziliyor. Test: yt-morphe run 49099191396 (publish kapalı).
  Onaydan sonra PR dalı `fix/shorts-ambient-status-bar-scrim`.
- **Bildiren 21.35.448'de denedi (fork .mpp, run 49101822632): sorun sürüyor.** Log test derlemesinden ama ambient logu yok.
  Geçici `TopProbe` (`efaffdb57` commit'i, yalnız test dalı; debug açıkken üstteki görünümleri, karartmayı, inset/video/pictureTop'u
  değişince loglar) eklendi, .mpp run 49107652895. Probe'lu log + ekran görüntüsü bekleniyor. PR'dan önce probe commit'i çıkarılır.
- **Probe logu (21.35.448):** karartma `reel_scrim_shorts_while_top` `[0,121][1080,445]`, #66000000→saydam: durum çubuğunun
  hemen altından başlıyor (bizim aradığımız id'ler yoktu, `scrim=none`). Video 226'da, `topFraction=0`. Düzeltme genişletildi:
  bu id de aranıyor, karartma durum çubuğunda ya da hemen altında başlıyorsa (`top <= inset`) durum çubuğuna üst rengiyle
  (GradientDrawable `getColors()[0]` × görünüm alfası) devam ediyor. .mpp run 49116341741 (probe hâlâ içinde), test bekleniyor.
- **Bildiren 21.35.448'de onayladı.** PR dalı `fix/shorts-ambient-status-bar-scrim` (`3a0be8603`, tek commit, probe yok,
  upstream `dev` `8c62f4886`). Kullanıcı için Amoled test APK: yt-morphe run 49124685010 (`test-build`). PR bağlantısı kullanıcıya
  verildi (Closes 6318). Kullanıcı kendi cihazında da onayladı, **upstream PR 6376** açıldı; bakımcı incelemesi bekleniyor.
  Dala bakımcı push ederse yerel commit'ten önce `origin`'den çekilir. Test dalı `claude/clever-tesla-ped5hl` probe'lu geçmiş olarak duruyor.
- **Bakımcı `f00aae453` ekledi:** bizim hatamız, karartma durumu yalnız `draw`'da kaydediliyordu; renkler gelmeden `draw` erken
  döndüğü için preDraw her karede yeniden çizim istiyordu (Shorts açıkken sürekli çizim). Durum `updateTopScrim`'de kaydediliyor;
  alttan başlayan karartma için `getColors()[0]` yerine drawable'ın üst satırı gerilerek çiziliyor; yardımcılar `StatusBarLight`
  içine taşındı. Ders: invalidate kararını veren durum, çizimin erken döndüğü yolda da güncellenmeli. Ana akış gri kartlarıyla
  ilgisi yok (yalnız Shorts açıkken). Bakımcı commit'iyle test APK: yt-morphe run 49137790416.
- **Gri kartlar (açılışta, dev.13'te yok):** test dalları dev.13'ten sonraki upstream commit'lerini de içeriyordu; neden büyük
  olasılıkla upstream `8c62f4886` "Remove the patch that disables RenderNext" (6355): RenderNext ile çizilen kartlar Litho
  kancalarından (`getLithoColor`, Feed view count rozetleri: logda "Duration badge not found") geçmiyor. Ayırmak için
  dev.13 + yalnız Shorts commit'leri: dal `claude/clever-tesla-ped5hl` (zorla yeniden kuruldu), yt-morphe run 49141762867.
  **Sonuç:** o derlemede kartlar normal, 6376 aklandı. "Duration badge not found" dev.13 derlemesinde de var (72 kez), ayırt
  edici değil. Kalan şüpheliler dev.13 sonrası 4 upstream commit'i; en olası `8c62f4886`. Kesinleştirmek için dev.13 + yalnız
  `8c62f4886` derlemesi önerildi; doğrulanırsa kullanıcı upstream'e bildirecek.

### 2026-12-12: Ambient renkler: ana sayfa üst çubuğu koyu, Shorts durum çubuğu (Shorts PR 6338 birleşti, ana sayfa bandı açık)

- **Dal `claude/upbeat-clarke-vou78i`** (upstream `dev` `e5c159037` üzerinde, tek commit). Test: yt-morphe `release.yml`,
  `morphe=RAMiK4/morphe-patches@claude/upbeat-clarke-vou78i`, publish kapalı (run 49031183445, artifact `test-build`).
- **Shorts (kullanıcı bildirimi, YouTube 21.35.448):** durum çubuğu üst çubukla kaynaşmıyor. Neden: eski hedeflerde video
  üst çubuğun altında başlıyor; üst çubuk (`BarLight`) parıltıyı videonun üstünden yukarı soldururken `StatusBarLight`
  degradeyi durum çubuğunun altından baştan başlatıyordu (sınırda daha parlak). Düzeltme: durum çubuğu degradesi
  `max(inset, pictureTop)`'tan başlıyor (`pictureTop`/`pictureBottom` yardımcıları `drawBars` ile ortak); video kayınca
  durum çubuğu yeniden çiziliyor. Yeni hedeflerde (video durum çubuğunda başlıyor) davranış aynı.
- **Ana sayfa (kullanıcı, 2.6.0-dev.11):** aşağı kaydırıp dönünce bazen logolu üst çubuk satırı tema rengine dönüyor
  (durum çubuğu ve çipler parlıyor). Koddan nedeni bulunamadı; geçici `TopBarProbe` (debug açıkken üst çubukla kesişen
  görünümlerin arka plan/ön plan/drawable alanlarını ve `shownPage`, `hasTransparentTopBar`, `shownLight` durumunu,
  değişince loglar) eklendi. İlk logda (35 kayıt) bant oluşmadı: her şey sarılı, `toolbarUnlit=false`. Bant tekrar çıkınca
  probe'lu derlemeyle log bekleniyor.
- **PR dalı `fix/shorts-ambient-status-bar`** (`6bb20ba1e`, yalnız Shorts düzeltmesi, probe yok, upstream `dev` `7918e67b5`).
  **Upstream PR 6338** açılır açılmaz birleşti (`579e3cb57`, değişiklik aynen). 21.35 kullanıcısının onayı gelmedi.
  Ana sayfa bandı açık: nedeni bulunursa ayrı PR; probe yalnız `claude/upbeat-clarke-vou78i` test dalında.
- **2026-12-13 ek bulgu (6376 test APK'sında, Shorts düzeltmesiyle ilgisiz):** ana akışta bazen kart gövdeleri renkli/saydam değil,
  nötr gri (#212121→#2b2b2b, `getLithoColor` ışığı uygulamamış; renk hesabı #212121'i saydam yapardı, yani durum sorunu).
  Bir görüntüde logo satırı bandı da var. Logda Shorts'tan Ana sayfaya dönüş (gizli sayfa yeniden gösteriliyor) Shorts kapanmadan
  önce oluyor; şüphe: dönüşte `lithoPending`/`lithoSeeThrough` yeniden seçilmiyor. Tetikleyici kullanıcıya soruldu.

### 2026-12-10: Cam küçük resim rozetleri (PR hazır, kullanıcı açacak)

- **İstek:** akış küçük resimlerindeki süre rozeti, izlenme (Feed view count), beğeni (RYD) ve Daha sonra izle/sıra düğmeleri
  cam navigasyon çubuğu ve cam menüler gibi buzlu cam olsun. Kullanıcı yt-morphe Amoled test derlemesinde (21.49.124, akış
  oynatma açık/kapalı) tümünü onayladı.
- **PR dalı `feat/glass-thumbnail-badges`** (tek commit `98347e506`, upstream `dev` `be3ba4aa3` üzerinde; çalışma dalı
  `claude/keen-ramanujan-ohfa5g` tüm ara commit'lerle duruyor). Yeni yama "Glass thumbnail badges", ayar `morphe_feed_glass_badges`
  (FEED_THUMBNAILS, varsayılan kapalı, yeniden başlatma, Android 12+, `GlassMenusAvailability`). Köşeler cam açıkken yüksekliğin
  %30'u. Ek düzeltme: çoklu resimli gönderilerde Daha sonra izle düğmesi (`hasHorizontalList`).
- **Yöntem:** küçük resim bulanık `RenderNode`'a kaydedilip rozet şekline kırpılır (ton, parlama, ince düz kenar);
  `RedrawWatcher` resim yüklenince kartı yeniden çizdirir. Yeni düzende süre rozeti ayrı host değil, küçük resim boyutundaki
  Litho host'un drawable'ları: obfuscated alanlarda yansıma ile `callback == host` drawable yolları bulunur (sıralı liste,
  yoksa arka plan yazının üstüne çizilir). Akış oynatmada video pencerenin altında SurfaceView: `BlurRegion` pencere bulanığı,
  video gösterilmeden önce küçük resim bulanığına düşer. Oynatıcının kendi süre rozeti (liste altındaki ayrı view) camdan
  görünüyordu; CLEAR işe yaramadı, rozet pencerede bulunup alpha 0 yapılır, onu gizleyen kart cam çizmeyince geri açılır.

### 2026-12-08: YouTube Music cam navigasyon çubuğu düzeltmeleri (upstream PR 6102 açık)

- **PR dalı `fix/music-glass-navigation-bar`** (tek commit `42e384049`, upstream `dev` `9c6044fff` üzerinde; çalışma dalı
  `claude/youtube-music-glass-navbar-spakht` aynı commit'te). PR dalları `fix/`/`feat/` adlı olur, `claude/` değil. Kullanıcı
  yt-music-morphe Amoled test derlemesinde tümünü onayladı; **upstream PR 6102** açıldı, bakımcı incelemesi bekleniyor.
  Dala bakımcı push ederse yerel commit'ten önce `origin`'den çekilir.
- **Seçili düğme:** `pivot_bar` Material `TabLayout`; uygulama seçimi yalnızca simgeyle gösteriyor (9.49.51'de `hjn.g(String)`,
  A/B bayrağı kapalıyken açılışta hiçbir sekme `isSelected` değil, sadece dokunuşta seçiliyor). Yeni kanca
  `NavigationButtonIconsFingerprint` (`matchOrNull`, eski sürümlerde `isSelected`'e düşer) → `navigationButtonIconSet(View, Z)`.
- **Ripple taşması:** `tabUnboundedRipple="true"`; maskesiz ripple arka planı olan ata (cam çubuk) üzerine çiziliyordu.
  Düğmelere gösterge şeklinde maskeli `RippleDrawable` veriliyor, cam kapanınca uygulamanınki geri konuyor.
- **Yeni ayarlar:** "Full width" (varsayılan açık, kapsül genişlik ayarı kadar), "Round" (varsayılan 0.3, açıkken 0.5 kenar).
  Kenar parlaklığı (çubuk ve mini oynatıcı) varsayılanı %30. Paylaşılan koda küçük ekler: `GlassCapsuleDrawable.getIndicatorBounds`,
  yarıçap değişince yolun yeniden kurulması, `getButtonsLayout(..., fullWidth)`, önizlemede `isFullWidth`/seçili düğme.
- **Yatay:** kapsül en fazla mini oynatıcı kartı kadar (`mini_player` ölçülüp pencere genişliğiyle saklanıyor).

### 2026-12-07: Interface ambient colors yeni kart düzeninde (upstream issue 6032, PR 6076 açık)

- **Sorun:** YouTube'un yeni A/B kartlarında küçük resmin altını bulanıklaştırıp kart rengine soldurduğu resim (Litho ImageView,
  1260x263, drawable `vsf`): açık temada küçük resmin hemen altında beyaz bant + keskin kenar, koyu temada kartın altında metadata'nın
  arkasında opak panel (ışık kart dolgusunu saydam yaptığı için). Ayrıca kanal sekme çubuğu (Home/Videos/Shorts/Playlists) AppBarLayout
  `offsetTopAndBottom` ile taşındığı için eski konumun ışığıyla kalıyordu.
- **Düzeltme:** `PageAmbientColors`: `thumbnailBlurKind` (aynı satırda üstte küçük resim; bitişikse soldurma, değilse ışıklı sayfada
  çizilmiyor), `ThumbnailBlurFade` ön planı (DST_IN, donanım katmanı); `drawnLocations` + `redrawMoved` (konumu değişen ışıklı görünüm
  yeniden çiziliyor). Test 21.47.483'te, kullanıcı onayladı (#224).
- **PR dalı `fix/interface-ambient-colors-feed-cards`** (`436d78a83`, tek commit, upstream `dev` `81be707c4`), **upstream PR 6076**,
  bakımcı incelemesi bekleniyor. Dala bakımcı push ederse yerel commit'ten önce `origin`'den çekilir. Çalışma dalı
  `fix/interface-ambient-colors-21-49` (teşhis commit'leriyle) geçmiş olarak duruyor. Teşhis yöntemi (probe, Litho drawable dökümü)
  arşivde.

### Önceki işler (özet; ayrıntı `docs/is-gunlugu-arsiv.md`)

Upstream PR durumları 2026-12-08'de doğrulandı (6076 ve 6102 dışında açık PR yok).

- **2026-11-29 Interface ambient colors (ana sayfa/kanal ışığı) ve Shorts ambient mode:** PR 5946 ve 5968 birleşti (bakımcı
  sadeleştirdi; dersleri Kalıcı notlarda).
- **2026-11-28 Shorts action buttons (Temiz ekran ve İndir düğmeleri):** PR 5546 birleşti.
- **2026-11-25 Glass menus pil tasarrufu, açılış geçişi, "Lütfen bekleyin":** PR 5324 birleşti. Amoled test ortamı ve
  `morphe-test/settings.json` notları arşivde.
- **2026-11-21 Glass menus:** PR 5107 (asıl yama), 5128 (alttaki menülerde boşluk), 5130 (yorum kutusunda titreme) birleşti.
  RLX tarafı (rlx PR 20, 21) birleşti; RLX kendi Glass menus'unu taşıyor, Morphe ile eşitlenirken kaldırılmalı (arşivde).
- **2026-11-18 Cam navigasyon çubuğu:** PR 4975 (alt boşluk, kenar çizgisi), 4991 (3 tuşlu gezinmede oda), 4971 (gizli mod,
  issue 4907) birleşti.
- **2026-11-18 Gönderi çevirisi metin boyutu:** PR 4972 birleşti.
- **2026-11-18 Akış önizlemesinde rozetler ve Daha sonra izle:** PR 4973 birleşti.
- **2026-11-15 Cam çubuk bulanık değil (issue 4831):** kod değişikliği yok; Android 14+ ve donanım hızlandırma gerekiyor.
- **2026-11-15 YT Music 9.30.53 cam mini oynatıcı (issue 4799):** dal `fix/music-glass-bar`, PR açılmadı; issue upstream 5117 ile düzeldi.
- **2026-11-15 Gönderi indirme düğmesi, farklı diller (issue 4660):** PR 4864 birleşti.
- **2026-11-15 Canlı yayından sonra Shorts'ta Hız yok (issue 4759):** PR 4893 birleşti.
- **2026-11-15 YT Music Beğenilenler Oynat düğmesi (issue 4693):** PR 4857 birleşti.
- **2026-11-15 Kart düzeninde Daha sonra izle düğmesi (issue 4802):** PR 4854 birleşti.
- **2026-11-14 Abonelikler Shorts rafında menü (issue 4814):** hata değil, kullanıcının "Feed flyout menu filter" ayarı.
- **2026-11-13 Glass minimal miniplayer:** PR 4801 birleşti.
- **2026-11-13 Küçük resimde izlenme ve beğeni tek satırda (RYD):** PR 4776 birleşti.
- **2026-11-07 Hızlı indir kalite menüsü (YTindir):** PR 4539 birleşmeden kapandı. Modda
  `addons/morphe/quick-download-quality-menu.patch` olarak var (yt-morphe).
- **2026-11-07 YouTube Music cam navigasyon çubuğu:** PR 4542 birleşti.
- **2026-11-05 Glass navigation bar düzeltmeleri:** PR 4452 (3 tuşlu gezinmede uzama, issue 4443) ve 4447 (açık temada Shorts
  beyaz panel) birleşti.
- **2026-11-02 Navigation bar cam stili:** PR 4338 ve 4426 birleşti. Açık: bir kullanıcıda "tema yaması hariç tutulunca açılışta
  çökme"; cam koduyla bağı görünmüyor, logcat gerekli.
- **2026-11-02 Copy text (seçilebilir metin):** PR 4317 birleşti.
- **2026-11-01 Patches update notice:** PR 4178 birleşti.
- **2026-10-29 RYD akış beğeni rozeti kararlılığı:** PR 4176 birleşti. Yana kaydırmalı raflarda rozet yok (tasarım gereği).
- **2026-10-29 Feed video actions düzeltmeleri:** PR 4172 birleşti. Açık: Abonelikler'de uzun kalınca kartlar arası boşluk
  kapanıyor (kaynağı belli değil, muhtemelen upstream "Feed card layout").
- **2026-10-29 Download post images eşleşme:** PR 4167 birleşti.
- **2026-10-29 Translate posts:** PR 4163 birleşti.
- **2026-10-26 Channel search gönderi araması:** PR 4078 birleşti.
- **2026-10-23 Download post images:** PR 3966 birleşti.
- **2026-10-22 Search comments:** PR 3942 birleşti.
- **Ekim ortası:** Feed video actions (3758), Feed view count (3862), RYD feed like count (3786), Quick download on tap (3883),
  Shorts menüsünde hız (3982) ve indirme (4099), diğer küçük düzeltmeler (3874, 3875, 3882, 3902) birleşti.
- **Fork `dev` dalında upstream'de olmayan 2 commit:** `28efd7a4` (RYD inset thumbnail ve kanal gönderileri),
  `d8d3286f` (Feed video actions yatay ızgara). Kullanıcının mı, çalışma dallarına katılacak mı belli değil.

## 2026-12-08 tarihinde taşınan kayıtlar

### 2026-12-07: Interface ambient colors ana sayfa/Abonelikler'de parça parça (upstream issue 6032, PR 6076)

- **Bildirim:** YouTube 21.49.124, 2.6.0-dev.3, açık tema. Işık kartların arasında görünüyor, küçük resimlerin altındaki başlık
  alanları beyaz/gri bant (keskin kenar, avatarın ortasında bitiyor; mor avatarlı kartta lavanta). Başka kullanıcı: "feed
  videoları otomatik oynarken".
- **Tahmin:** upstream `bd2d77548` (4 Aralık, dev.3'te): "Feed card layout" Default'ta yeni A/B kartlarına bulanık arka plan
  yerine avatar parıltısı (`setEnableColorSampledBackground` + `setEnableMetadataBackground`) veriyor; bu arka planlar opak,
  Litho renk kancamız düz renk görmediği için saydam yapılamıyor. "Cards with avatar glow" düzeni de aynı olmalı.
- **Dal `fix/interface-ambient-colors-21-49`** (upstream `dev` `b0b5a895f`): commit `61e6baa0a` yalnızca teşhis: ışıklı sayfada 2 sn'de
  bir geniş görünümlerin arka planı ve alanlarındaki (Litho mount) drawable'lar ("Page ambient colors DEBUG dump"), geniş Litho
  renk kararları ("Page ambient colors DEBUG litho color:"). Test APK yt-morphe run 47845561960 (#217, 21.47.483). Kullanıcı
  Feed card layout'u "Cards with avatar glow" yapıp log alacak.
- Kullanıcı: issue'da düzen "Cards" (avatar parıltısı değil). Test #217 logu (yalnızca koyu tema, açık tema rengi özel `#F0F0F0`):
  kart dolgusu `vvr` ff212121 → 2cffffff doğru; ekranda koyu temada başlık bandı 393836 (doğru), altındaki yuvarlak metadata paneli
  232220 opak; açık temada küçük resim altında dddddd→fbfbfb opak dikey gradyan, altında keskin kenar. Kart host'ları `hfh`,
  metin `hpc` drawable'ı taşıyor, gradyan Litho renk kancasına gelmiyor. Commit `3a9ed3ed1`: dump `hfh` içini (iç drawable,
  Paint/Shader, renk alanları) yazıyor. Test APK run 47856443082 (#218); açık temada log istenecek.
- Test #218 logları (açık tema feed oynatma kapalı/açık, koyu): kart dolgusu `vvr` (APK'da yalnızca düz renk + köşe; `vjp` köşe
  ayarı, native UPB mesajı) ffffffff → SEE-THROUGH doğru. Açık temada küçük resmin altındaki ~264 px gri→beyaz (dd→fb) opak bant
  ne kart host'unun ne de genişliği yarıdan büyük bir drawable'ın içinde: başka görünüm (ImageView içeriği, foreground?) çiziyor.
  Commit `1268b6de8`: ilk küçük resmin 40/150/300 px altında probe (çizim sırasıyla görünümler, bg/fg/image, Litho drawable'ları,
  ekrandaki renk). Test APK run 47862960661 (#219).
- Test #219 probe: bant, küçük resmin hemen altındaki 1260x263 **ImageView** (Litho bitmap drawable `vsf`): yeni A/B kartlarının küçük
  resmin altını bulanıklaştırıp kart rengine soldurduğu resim. Kart dolgusu saydam olunca açık temada beyaz bant + keskin kenar.
  Commit **`8c166ac07`** (teşhis kodu çıktı, dosya upstream + düzeltme): ışıklı sayfada sayfa genişliğinde, alçak (≤ genişliğin %30'u),
  aynı satırda bir küçük resmin hemen altındaki ImageView'e `ThumbnailBlurFade` ön planı (DST_IN dikey gradyan, %15'ten sonra
  saydamlaşıyor) + donanım katmanı; Litho görünümü başka resme kullanınca kaldırılıyor. Debug log "Page ambient colors fades a
  thumbnail blur:". Test APK run 47878630365 (#220).
- Test #220: açık temada Ana sayfa düzeldi, Music sekmesindeki kartlarda kesik sürüyor (soldurma uygulanmamış); koyu temada
  metadata paneli kullanıcıya göre iyi. Log gelmedi. Tahmin: resim yerleşimden sonra yükleniyor, `getDrawable() == null` iken atlanıyordu.
  Commit `6c062d60b`: drawable şartı kaldırıldı. Test APK run 47884651320 (#221).
- Kullanıcı: koyu temadaki yuvarlak metadata paneli iyi DEĞİL, düzeltilecek. #220 logları: açıkta 30 soldurma, koyuda hiç yok.
  Koyu ekranda panel opak nötr 212121→2b2b2b (üstü ve altı ışıklı); Litho renk kancasındaki ff212121→2cffffff bu değil. Commit
  `120576845` (teşhis, #221 üstüne): küçük resmin 150/300/380/450 px altında, kenarda ve ortada probe + geniş Litho renk kararları.
  Test APK run 47888188469 (#222): koyu temada log istenecek (açık temada #221 kontrolü de bu derlemede).
- Test #222 koyu tema probe: panel de aynı bulanık resim (1260x263 ImageView `vsf`), ama kartın en altında (kart 944-1390, resim
  1127'de, clipToOutline'lı host içinde), küçük resme bitişik değil, bu yüzden tanınmıyordu. Commit **`28c19e5bb`** (teşhis kodu
  yine çıktı): `thumbnailBlurKind`: aynı satırda üstte küçük resim varsa bitişikse BLUR_BELOW_THUMBNAIL (soldurma), değilse
  BLUR_BEHIND_METADATA (ışıklı sayfada hiç çizilmiyor, CLEAR). Test APK run 47911824655 (#223).
- Test #223: metadata paneli onaylandı. Yeni sorun (eskiden de vardı): kanal sekme çubuğu (Home/Videos/Shorts/Playlists) kaydırınca
  ışıksız (açıkta düz açık, koyuda siyah), dururken ışığın en üst hâli. Sebep (koddan): AppBarLayout görünümleri
  `offsetTopAndBottom` ile taşıyor, sarmalayıcı yeniden çizilmiyor, ışık eski pencere konumunda kalıyor. Commit `e096a1e7e`: `drawOverlay`
  çizildiği konumu kaydediyor (`drawnLocations`), onPreDraw'da konumu değişen görünüm invalidate (`redrawMoved`). Test APK #224.
- **Kullanıcı onayladı (#224, 2026-12-08):** sekme çubuğu ve yeni kart düzeni düzeldi. Temizlik (debug log, alanlar sınıf başına,
  statik `DST_IN`, `drawOverlay` javadoc'u yerinde). PR dalı **`fix/interface-ambient-colors-feed-cards`** (`436d78a83`, tek commit,
  upstream `dev` `81be707c4` üzerinde, çakışmasız); çalışma dalı `fix/interface-ambient-colors-21-49` geçmiş olarak duruyor. Derleme
  kontrolü test APK run 47940546745 (#225). Karşılaştırma bağlantısı verildi (Closes 6032), PR'ı kullanıcı açacak.
- **PR açıldı (2026-12-08): upstream PR 6076** (dal `fix/interface-ambient-colors-feed-cards`), bakımcı incelemesi bekleniyor. Dala
  bakımcı push ederse yerel commit'ten önce `origin`'den çekilir.

### 2026-11-29: Ana sayfa ve kanal sayfasında ortam renkleri

- **İstek:** "Sen" sekmesindeki avatar renk gradyanı gibi; ana sayfada görünen küçük resimlerden, kanal sayfasında
  banner/avatardan renkler sayfanın üstünden yayılsın.
- **Commit `3513f6478`** (dal `claude/fervent-bohr-h6pyfy`, upstream `dev` `9586ffd37` / v2.5.0-dev.5 üzerinde):
  `ambientlight/PageAmbientColors`, Ambient mode yamasında yeni ayarlar `morphe_ambient_home_page`,
  `morphe_ambient_channel_page` (Android 8+, varsayılan kapalı). `addBrowseIdHook` ile sayfa türü; pencereyi dolduran
  en büyük görünür RecyclerView sayfa listesi sayılıyor, arka planı orijinali + iki radyal gradyan çizen drawable'la
  sarılıyor. Renkler `PixelCopy` (pencere, 48 px genişlik) ile, bizim ışığa benzeyen pikseller hariç, ton histogramından.
  Ana sayfa sabit, kaydırma durunca (450 ms) renk değiştiriyor; kanal ışığı içerikle kayıyor. Üst çubuk
  (`NavigationBar.getToolbarLayout`, yeni) ışığın üst kısmını gösteriyor. Debug log: "Page ambient colors".
- Test APK yt-morphe run 46271166362 (#171); yerelde derlenmedi. Cihaz denemesi bekleniyor (Litho kartların opak
  arka planı ışığı örtebilir, üst çubuğun rengi iç görünümden geliyor olabilir: loga bakılacak).
- Test #171: çalışıyor ama yetersiz. Log: kanal listesi 1260x2317, başlık (banner/avatar) listenin dışında, renk ilk
  videodan geliyordu; kanal sekmeleri ve ana sayfa üst sekmeleri ayrı listeler, ışık yalnızca ilk listede; sekme şeridi
  opak. İstekler: ekranın en az ortasına kadar, tek/birkaç baskın renkten "premium" yansıma.
- **Commit `d83a055e4`:** ışık artık browse fragment'ın kök görünümünde (yeni kancalar `addBrowseFragmentHook`,
  `addBrowseViewHook`: onCreateView dönüşü), tüm sekmeleri kapsıyor; içinde sayfa renginde opak (`ColorDrawable`/
  `GradientDrawable`) arka planlar şeffaf yapılıyor (yerleşim değişince yeniden). Çizim pencere koordinatında, üstten
  yüksekliğin %72'sine: dikey yumuşak düşüş + sol üst parlaklık + gerekirse sağ üstte ikinci renk. Akış sayfaları:
  FEwhat_to_watch, FEsubscriptions, FEtrending, FEexplore. Kanal rengi araç çubuğunun altından genişliğin yarısı kadar
  bölgeden, yalnızca ilk 5 sn. Debug log: "Page ambient colors cleared: N kept backgrounds: [...]" (temizlenmeyen
  geniş arka planlar). Test APK yt-morphe run 46278228835 (#172).
- Test #172: ışık hiç yok, logda hiç `PageAmbientColors` satırı yok (yeni kancalar ya da eşleştirme çalışmadı;
  sebep bilinmiyor). Üst çubuktaki cam bulanıklık YouTube'un kendi davranışı (kaydırınca), kullanıcı memnun.
  Kanal rengi örneği için kullanıcı "Sen" sekmesi ekran görüntüsü verdi (yeşil, sol üstten, ekranın ~%55'ine).
- **Commit `e9159c1d0`:** her kancaya debug log ("Page ambient colors browse id:", "... view created:"); görünüm
  bulunamazsa fragment'ın View alanlarından yansıma ile (en büyükler arasında en derindeki, kap değil), 200 ms
  aralıkla 15 deneme. Test APK yt-morphe run 46280239820 (#173).
- Test #173 logu: "browse id: ... fragment: String" — setter'daki `findFreeRegister` yazmacı `p0` ile çakışıyor,
  `p0` String oluyor. onCreateView kancası çalışıyor (CoordinatorLayout, fragment `muw` ana/Sen, `mts` kanal).
- **Commit `823c270b6`:** `addBrowseFragmentHook` browse id okunmadan önceye (`browseIdInsertIndex - 2`) ekleniyor,
  `browseIdInsertIndex` bir artırılıyor. Test APK yt-morphe run 46283845659 (#174).
- Test #174: renkler doğru. Sorunlar: kaydırırken renk ilk küçük resimde kalıyor (yalnızca durunca, yavaş değişiyor),
  kaydırınca kategori şeridi siyah (log: `frosted_top_bar_backdrop` bulanıklığı listeyi bulanıklaştırıyor, ışığı değil),
  ışık fazla güçlü, yatayda ışığın sonu keskin (köşe radyal gradyanı genişlikten büyük, `reach`'te kesiliyor),
  "Sen" sekmesinde ana sayfa ışığı kısa süre görünüyor (sayfadan çıkarken eski browse id de yeniden veriliyor).
- **Commit `ac5e757d9`:** yalnızca son browse id'si verilen fragment parlıyor (`currentFragmentRef`, değişince eski ışık
  hemen kayboluyor); kaydırırken 250 ms'de bir örnekleme (önce yalnızca duruşta), geçiş 500 ms; koyu pikseller (v<0.28)
  ve ışığa yakın pikseller (48) sayılmıyor (eski renkte takılmasın); `frosted_top_bar_backdrop` arka planı sarılıp ışık
  SRC_ATOP ile üstüne; araç çubuğu sayfanın içindeyse ışık ikinci kez çizilmiyor; güç 0xD8→0xB8, köşe 0xA0→0x78;
  radyal gradyanlar dikey ölçekle `reach` içinde bitiyor. Test APK yt-morphe run 46291526363 (#175).
- Test #175: renk geçişleri onaylandı. Sorunlar: kaydırma başında ve sekme geçişinde bir kare ışıksız (log: YouTube
  `frosted_top_bar_backdrop` arka planını kaydırmada yeniden atıyor; ana sayfa her sekme dönüşünde yeniden oluşuyor,
  yeni ışık renksiz başlıyordu), Shorts rafı ve Abonelikler kanal çubuğu siyah (Litho dolguları), kanal araç çubuğu
  kaydırınca saydam kalıyor (silinen arka plana YouTube alfa veriyordu), bildirim rozetinde siyah halka, kanal Hakkında
  araç çubuğu siyah. İstek: ışık ekranın ~3/4'üne yumuşak insin; ayar tek olsun, Genel'de tema renklerinin üstünde.
- **Commit `11faa2f8e`:** arka planlar silinmiyor, sarılıyor (`ColorLight` ColorDrawable alt sınıfı, renk/alfa asıl
  drawable'a gidiyor; diğerleri `ToolbarLight`), ışık SRC_ATOP ile üstlerine; düzende eşzamanlı, her karede (OnPreDraw)
  YouTube'un yeniden attığı arka planlar tekrar sarılıyor. Yeni ışık son sayfanın renkleriyle başlıyor. Litho: Ambient
  mode'un Litho renk kancası (`AmbientLightController.getLithoColor`) önce `PageAmbientColors.getLithoColor`'a soruyor:
  sayfa renginde geniş dolgular parlayan sayfadaysa saydam (bağlanmamışsa bekletilip OnPreDraw'da yeniden). Rozet
  halkası (`new_content_count/dot`) kaldırılıyor. REACH 0.86, uzun yumuşak düşüş. Tek ayar `morphe_interface_ambient_colors`
  ("Interface ambient colors"), `ThemePatch` finalize'da tema renkleri kategorisinin başına (`themeColorLeadingPreferences`).
  Test APK yt-morphe run 46300237256 (#176).
- Test #176: titreme, yayılma, rozet halkası, ayar yeri onaylandı. Hâlâ: Shorts rafı/Abonelikler kanal çubuğu siyah
  (Litho kancası logda hiç görünmüyor; eşik ±12 dardı), kanal araç çubuğu kaydırınca saydam (log: `Toolbar` ColorDrawable
  sarılıyor; YouTube'un tasarımı saydam çubuk + bulanıklık), Hakkında araç çubuğu siyah (görünüm arka planı değil,
  muhtemelen appbar `kbl` dolgusu), "Sen"e geçişte anlık keskin kesik (sayfa dışındaki araç çubuğuna düz ışık), kanal
  sayfasında durum çubuğu siyah.
- **Commit'ler `d97d7de14`, `28b371506`:** kanal sayfalarında üstteki `Toolbar` her zaman sayfa rengi + ışıkla dolu
  (`makeOpaqueToolbar`, opak `ColorLight`/`ToolbarLight`; yatayda bannerın üst kısmını örtebilir); sayfa dışında ışık
  yalnızca SRC_ATOP (keskin kesik gitmeli); durum çubuğu rengi sayfa rengindeyse saydam yapılıp pencere arka planına
  (decor) yalnızca sayfanın dışında ışık; Litho: `AmbientLightMath.seeThroughColor` (izleme sayfasıyla aynı kural),
  ana iş parçacığı dışından gelenler bekletiliyor, debug log "Page ambient colors Litho fill:". Ayar açıklaması
  yenilendi. Test APK yt-morphe run 46306100899 (#177).
- Test #177: Shorts rafı, kanal çubuğu, kanal araç çubuğu ve Hakkında onaylandı. Kanal durum çubuğu hâlâ siyah,
  "Siz"e geçişte kesik duruyor (kullanıcı: kendi rengi olduğu için bırakılabilir). İstek: üstte toplam ~%80.
- **Commit `7d647da80`:** üstte dikey 0xA8 + köşe 0x60 (~%80); alt çubukta Ana sayfa/Abonelikler dışında bir sekmeye
  geçilince (`NavigationBar` dinleyicisi, `navigatingAway`) ışık browse id gelmeden kapanıyor; CoordinatorLayout/
  CollapsingToolbarLayout/AppBarLayout'un arka plan dışındaki sayfa renginde ColorDrawable alanları (durum çubuğu
  dolgusu) alfa 0. Debug log: "Page ambient colors status bar:", "Page ambient colors scrims of". Test APK run
  46309874700 (#178).
- Test #178: Siz'e geçişte ilk karede keskin kesik sürüyor (ayar kapalıyken de var mı sorulacak), kanal durum çubuğu hâlâ siyah
  (ekran görüntüsünde saf siyah, ışık y≈147'den başlıyor), log dosyası gelmedi. İstek: üstte ~%85; Shorts üst/alt çubukları.
- **Commit `c4080d7ef`** (yeni oturum dalı **`claude/ambient-colors-continuation-cbu5ph`**, `7d647da80` üzerinde): dikey 0xB8 + köşe
  0x70 (~%85); sayfanın üstünden yukarıda kalan görünümlerin (ataları, kardeşleri) sayfa renginde arka planları sarılıyor,
  ışık yalnızca sayfanın dışında (`outsidePage`, asıl arka plan sayfanın altında da çiziliyor); scrim adaylarına DrawerLayout/
  Insets eklendi. Debug log: "Page ambient colors status bar band:" (durum çubuğu bandındaki görünümler), Shorts açılınca
  "Page ambient colors Shorts status bar:/bottom:" (Shorts çubukları için teşhis, henüz ışık yok). Test APK yt-morphe run
  46353420291 (#179).
- Test #179 logu: durum çubuğunu YouTube'un `global_status_bar_view`'ı (1260x147, her şeyin üstünde, ana sayfada 0x99/0xFF siyah,
  kanalda 0) çiziyor; bizim sarmalayıcı yeniden çizilmediği için koyu/eski renkte kalıyordu (ana sayfa da etkilendi). Kanal
  rengi kaydırınca videolardan alınabiliyordu (başlık listenin içinde). "Siz" kesiği YouTube'un kendisi (ayar kapalıyken de var).
  Shorts: video çevresi `fragment_container_view` vb. siyah ColorDrawable, alt çubuk arkası `slim_status_bar_player_container`.
- **Commit `a35e194fd`:** `global_status_bar_view` ışıklı sayfada hiç çizilmiyor (`hiddenWhenLit`), altındaki ışık görünüyor; sayfa
  dışı sarmalayıcılar ışık değişince invalidate ediliyor; kanal sayfası bir kez kaydırılınca bir daha örneklenmiyor
  (`channelScrolled`). Yeni `ShortsAmbientColors`: ekran ortasındaki video yüzeyinden (PixelCopy/TextureView) 400 ms'de bir üst ve
  alt kenar rengi; pencere genişliğinde siyah arka planlar (`BarLight`, ColorDrawable alt sınıfı) videonun üstünde/altında
  videodan uzaklaştıkça azalan ışık (0xD0→0x58), alt çubuğun arkası dahil. Debug log: "Shorts ambient colors video:".
  Test APK yt-morphe run 46365943229 (#180).
- Test #180: durum çubuğu onaylandı (ana sayfa ve kanal). Sorunlar: kanal rengi önceki sayfada takılıyor (log: kanalda hiç
  örnek alınmıyor; `channelScrolled` pencerenin her kaydırma olayıyla, yüklenirken de, açılıyordu), açılışta kısa süre karışık
  renkler (araç çubuğu ışıksız), Shorts'ta video yüzeyi tüm alanı kaplıyor (`SurfaceView 0,147-1260,2590`): siyah bantlar
  videonun içinde, yalnızca durum çubuğu ve alt çubuk arkası renkleniyordu.
- **Commit `6e825113a`:** kanal kaydırması banner'dan (sayfa genişliğinin %90'ı geniş en büyük ImageView) anlaşılıyor, ilk
  konumundan yukarı kaydıysa veya listeden çıktıysa örnek yok; kanalda örnekler 14 sn'ye kadar (`CHANNEL_SAMPLES_MS`).
  onPreDraw'da araç çubuğu sarılmamışsa sarılıyor. Shorts: 24x96 örnekte videonun kendi siyah satırları (her kanal ≤18)
  bulunuyor, renk resmin kenarından; ışık video yüzeyinin `ViewOverlay`'ine (`VideoBarsLight`) ve arkadaki siyah
  arka planlara aynı pencere koordinatlarında çiziliyor. Test APK yt-morphe run 46374722381 (#181).
- Test #181: kanal rengi onaylandı. Shorts: tam 9:16 videolarda durum çubuğu ve alt çubuk arkası 0x0f0f0f kalıyor (log:
  `slim_status_bar_player_container` arka planı YouTube tarafından yeniden atanıyor, `pane_fragment_container`'ı sayfa kodu
  ColorLight ile yeniden sarıyordu; durum çubuğu bandı muhtemelen CollapsingToolbarLayout'un kendi scrim'i). Kaydırırken bant
  ışığı diğer Short'un resminin üstüne biniyordu. Soğuk açılışta bazen üst kısım (araç çubuğu + durum çubuğu) ışıksız kalıyor.
- **Commit `4d9cbfa3e`:** Shorts: videonun ataları her tick'te sarılıyor, sayfa kodu `BarLight`'a dokunmuyor
  (`isShortsLight`), `toolbar_container`'ın koyu ColorDrawable alanları (scrim) `BarLight` ile değiştiriliyor (log "Shorts
  ambient colors status bar scrim:"); her karede video konumu izleniyor, hareket ederken ve duruştan 350 ms sonrasına kadar
  bant ışığı çizilmiyor ve örnek alınmıyor. Sayfa: ışıksız çizilmiş sarmalayıcılar (`drewUnlit`) renk gelince yeniden çiziliyor.
  Test APK yt-morphe run 46422796477 (#182).
- Test #182: kaydırmada binme daha iyi (kalabilir). Shorts durum çubuğu ve alt şerit hâlâ 0x0f0f0f; soğuk açılışta üst kısım
  (0-315 px) hâlâ ışıksız. Log: "status bar scrim" satırı yok; alt şeridi cam çubuk kendisi boyuyor
  (`GlassCapsuleDrawable` STYLE_DARK_PLAYER `drawColor(darkPlayerBarColor)`).
- **Commit `79ad4871d`:** `GlassCapsuleDrawable.Host.drawDarkPlayerBar` (varsayılan drawColor), YouTube host'u ardından
  `ShortsAmbientColors.drawBarGlow` çağırıyor. Shorts: `appbar_layout`/`toolbar_container`'ın Drawable tipindeki tüm alanları
  (arka plan hariç, ör. AppBarLayout status bar foreground) `ScrimLight` ile sarılıyor (katman + SRC_ATOP ışık); log "Shorts
  ambient colors bar drawable:". Sayfa: AppBarLayout'un Drawable alanları `ToolbarLight` ile (arka planı değil, YouTube kendi
  türüne çevirebilir), ışıksız çizildiyse renk gelince yeniden; log "Page ambient colors app bar drawable:". Tahmin: üstteki
  0x0f bant AppBarLayout'un status bar foreground'u. Test APK yt-morphe run 46485207850 (#183).
- Test #183: çökme yok, iki sorun da sürüyor. Log: AppBarLayout'ta Drawable tipli alan yok (tahmin tutmadı), Shorts'ta yalnızca
  `MainCollapsingToolbarLayout.h` (ColorDrawable) sarıldı. Durum çubuğu bandını kimin boyadığı hâlâ bilinmiyor.
- **Commit `b7a7d1a71`:** teşhis: `PageAmbientColors.probe` bir noktadaki görünümleri çizim sırasıyla (arka plan, sarmalayıcının
  aslı, "unlit") ve PixelCopy ile ekrandaki rengi yazıyor: sayfa ışıklandıktan 3 sn sonra durum çubuğu ve üst çubuk, Shorts
  açıldıktan 2,5 sn sonra durum çubuğu ve alt çubuk; "Shorts ambient colors state:". Shorts ışığı ekran kenarında 0x58→0x90.
  Test APK yt-morphe run 46513172841 (#184). Litho yol logları bu iş için gerekmiyor (kullanıcıya söylendi).
- Test #184 logu (Shorts probe): durum çubuğunda en son çizilenler `toolbar_container` (CTL `h` scrim'i ScrimLight) ve
  `global_status_bar_view` (0); ekran 0x0f0f0f, yani videonun üstündeki BarLight'lardan sonra biri koyu dolgu çiziyor (kim olduğu
  kesinleşmedi). Alt şeritte son çizen cam çubuk (`drawDarkPlayerBar`); renkler gelince `pivot_bar` yeniden çizilmiyordu
  (`invalidateAll` onu kapsamıyordu). Sayfa probe'ları hep ışıklı, soğuk açılış sorunu bu logda görülmedi.
- **Commit `2eedbe6ad`:** cam çubuk `drawBarGlow`'da hatırlanıp renk değişince invalidate ediliyor; durum çubuğu bandı
  (`getSystemWindowInsetTop`) pencerenin (decor) `ViewOverlay`'inde `StatusBarLight` ile siyah + üst renk ışığı olarak her şeyin
  üstüne çiziliyor (yalnızca Shorts ışığı açıkken). Test APK yt-morphe run 46522480721 (#185).
- Test #185: Shorts durum çubuğu ve alt şerit onaylandı, kaydırmada sorun yok. Soğuk açılışta üst kısım hâlâ ışıksız ama logdaki
  probe'lar (3 sn sonra, ekran ortası) ışıklı gösteriyor: ne zaman/nerede ışıksız olduğu bilinmiyor. Bannersız kanalda renk önceki
  sayfada kalıyordu (log: "too little color 9.1 of 1152", eşik %1; avatar koyu sayfada küçük).
- **Commit `85f022d73`:** bannersız kanalda örnek alanı avatar (alandaki en büyük kare ImageView, genişliğin %8-45'i); soğuk açılışta
  ilk sayfa için 0,5/1,5/6/12 sn'de üç x konumunda (kenarlar ve orta) durum çubuğu/üst çubuk probe'u ("probe cold start ...").
  Test APK yt-morphe run 46611944138 (#186). Kullanıcı isteği: soğuk açılış çözülemezse kod toplanıp PR açılacak.
- Test #186 (ekran görüntüsü: yükleme iskeleti görünürken yalnızca üst panel 0-315 px 0x0f, altı ışıklı). Log: 500 ms'de pencerede
  her şeyden sonra çizilen tam pencere `6:FrameLayout` (ColorLight ff0f0f0f, `glowAroundPage` sarmış, `outsidePage`), 1500 ms'de
  yok ve üst ışıklı. Bannersız kanallarda örnek alanı değişmemiş (1152 piksel): avatar ImageView değil (Litho), `findAvatar` boşa;
  renkli avatarlarda "too little color" 7-9 (eşik 11,5), gri avatarlarda ~0-1.
- **Commit `a42e2ab2e`:** sayfadan sonra (üstünde) çizilen sarmalayıcılara `outsidePage` verilmiyor (`isDrawnAfter`), tüm ışık
  üstlerine; kanalda renk eşiği %0,3; kanal kendi rengini hiç almazsa son örnekten sonra ışık sönüyor (`fadeOut`, log "no colors,
  fading out"), önceki sayfanın rengi kalmıyor. Test APK yt-morphe run 46624905624 (#187).
- Test #187: bannersız kanalda avatar rengi onaylandı. Gri avatarda sönme çok geç (~15 sn). Soğuk açılışta yükleme iskeleti
  görünürken üst panel hâlâ ışıksız (içerik yüklenince düzeliyor); log: 500 ms'de probe artık ışıklı. Kullanıcı kararı: böyle
  gönderilebilir.
- **PR dalı `feat/interface-ambient-colors`** (`badeaddef`, tek commit, upstream `dev` `3e9dc1f64` üzerinde, çakışmasız): teşhis
  kodu (probe, collectBand, logShortsBars, soğuk açılış probe'ları) çıkarıldı, gri kanalda sönme 3,5 sn'de (`CHANNEL_NO_COLORS_MS`),
  ayar açıklamasına Shorts eklendi. Çalışma dalı `claude/ambient-colors-continuation-cbu5ph` (`chore` commit'iyle aynı kod).
  Test APK yt-morphe run 46628429273 (#188). Karşılaştırma bağlantısı verildi, PR'ı kullanıcı açacak.
- Test #188: Shorts'a girip çıktıktan sonra ana sayfa üst kısmı (durum + üst çubuk + kategori, 0-483 px) 0x0f. Log: Shorts
  `MainCollapsingToolbarLayout.g` (yeni, ColorDrawable) ve `.h`'yi ScrimLight ile sarıyor, kapanınca geri verilmiyordu; sayfa kodu
  (`hideStatusBarScrims`, görünüm başına bir kez) ScrimLight'ı göremiyordu. Commit `dea0c02c7` (PR dalına ikinci commit, force-push
  izni yok; çalışma dalında `1cee81312`): Shorts kapanınca alanlar asıllarına dönüyor, `PageAmbientColors.checkScrimsAgain` ile
  yeniden gizleniyor. Test APK yt-morphe run 46644981791 (#189).
- Test #189: ana sayfa üst kısmı (0-483 px, yeni üst sekmeler Home/Subs/Music/Live/More dahil) hâlâ 0x0f; log: Shorts kapanınca
  restore hiç olmamış (Shorts'un CTL'si başka örnek olabilir), yani sebep o değil. Tahmin: upstream `d6b976928` (sunucunun sayfa
  rengi kapatıldı) sonrası appbar arka planı `kbl` opak doluyor; `kbl` hep "kept" kalıyordu. Shorts: karanlık sahne (9:16) siyah
  bant sanılıp ışık videonun üstüne biniyordu. Ana sayfadan kanala ilk geçişte kısa renk geçişi: kullanıcı "kalabilir" dedi.
- **PR dalı tek commit `65a736f3a`** (kullanıcı izniyle force-push, upstream `dev` `3e9dc1f64`); çalışma dalında ayrı commit:
  appbar'ın düz renk olmayan arka planı `ToolbarLight` ile sarılıyor (ışık yalnızca dolu yerlere, log "Page ambient colors app bar
  background:"); Shorts bantları yalnızca alt ve üst eşitse (fark ≤ %25) ve iki örnekte aynı kalırsa. Test APK run 46654551155
  (#190). Testler bitmeden PR açılmayacak (kullanıcı kararı).
- **Kullanıcı onayladı (#190, 2026-12-01):** ana sayfa/sekmelerin üstü ve soğuk açılış ışıklı, Shorts iyi. Son temizlik (çalışmayan
  `findAvatar`, "too little color" ve appbar logları) PR dalında tek commit **`13c1e826d`** (upstream `dev` `3e9dc1f64`), çalışma dalında
  `691472bc2`. Derleme kontrolü için test APK run 46663350515 (#191). **PR'ı kullanıcı bir sonraki dev sürümü çıktıktan sonra açacak:**
  o zaman dal yeni upstream `dev`'e taşınıp (çakışma kontrolü) karşılaştırma bağlantısı yeniden verilecek.
- **Yeni tabana taşındı (2026-12-05, Morphe 2.5.0 çıktı):** #191 yeşildi. PR dalı tek commit **`476186b38`** (upstream `dev` `0e58dd41c`,
  v2.6.0-dev.1+34). Çakışmalar: `Settings.java` ve `strings.xml` upstream'de yeniden düzenlenmiş (satırlar yeniden eklendi), tema
  renkleri artık `PreferenceScreen.APPEARANCE`'ta (ayar orada, tema renklerinin üstünde). Upstream browse id kancasını yeniden yazdı
  (`browseIdInsertIndex` yok, kancalar `patch_showBrowseId` içinde index 2, v0 = browse id, p0 = fragment): `addBrowseFragmentHook`
  artık index 2'ye ekliyor (kendisinden önce eklenen browse id kancalarından önce çalışır). Test APK yt-morphe run 47552186594 (#200).
- **Karar (2026-12-05): iki PR, ayar tek (`morphe_interface_ambient_colors`).** Önce Shorts: dal **`feat/shorts-ambient-colors`**
  (`f6fd0f657`, tek commit, upstream `dev` `0e58dd41c`): `ShortsAmbientColors` (+ `initialize()`, ana activity onCreate'ten
  `MainActivityOnCreateFingerprint` ile; `checkScrimsAgain` çağrısı ve `isShortsLight` çıkarıldı, PR 2 geri ekleyecek), cam çubuk kancası,
  `themeColorLeadingPreferences`, açıklama yalnızca Shorts. Test APK yt-morphe run 47555918691 (#201), cihazda denenecek.
  PR 2 (sayfalar) sonra bunun üstüne kurulacak: `PageAmbientColors`'taki ShortsPlayerState gözlemcisi çıkarılacak.
- **Test #201 onaylandı. Kullanıcı kararı (2026-12-05): iki ayrı ayar.** PR 1 dal `feat/shorts-ambient-colors` tek commit **`708d680fc`**:
  `morphe_shorts_ambient_mode` ("Shorts ambient mode", Shorts oynatıcı ekranı, varsayılan kapalı), ThemePatch değişikliği yok.
  PR 2 dal `feat/interface-ambient-colors` = PR 1 + **`dadba0989`**: `morphe_interface_ambient_colors` yalnızca ana sayfa/kanal, Görünüm'de
  tema renklerinin üstünde (`themeColorLeadingPreferences`), Shorts gözlemcisi sayfa kodundan çıktı. Test APK #202 (run 47562736455,
  ikisini birden içeriyor). PR 1 karşılaştırma bağlantısı verildi (Tested on YouTube 21.47.483), PR'ı kullanıcı açacak. PR 2 bağlantısı
  PR 1 numarası belli olunca verilecek; PR 1 birleşince PR 2 tek commit'e indirilecek.
- **Test #202:** Shorts ve ayar yerleri onaylandı. Sayfalarda: hızlı yukarı kaydırınca ana sayfa üst çubuğu koyu bant, kanal başlığı
  (ad/avatar) bazen koyu, "Siz"de durum çubuğu bazen tema renginde/kaydırınca karışık. Sebep (APK 21.47.483): upstream `adf339284`
  (5 Aralık, rebase'le geldi) `45826171` (sayfa geçişi), `45850330` (kanal başlığı) ve tabs bar `45830993` bayraklarını false yapıyor;
  false iken `pta.aJ` üst çubuk kabına (`pta.t`) kalıcı tema rengi veriyor. PR 2 commit **`a5bfbaf4e`**: ThemePatch bu üç override'da
  `ThemePatch.useTransparentTopBar(Z)Z` çağırıyor (ayar açıkken YouTube'un değeri, kapalıyken false). Test APK run 47570222268 (#203).
  Kullanıcıya Shorts PR'ını açabileceği söylendi.
- Test #203: ana sayfa ve kanal onaylandı. "Siz" sekmesinde ayar açıkken durum çubuğu önce koyu, kaydırınca altı saydam (ayar
  kapalıyken YouTube'un gradyanı doğru). "Siz" ana sayfayla aynı fragment (`muw`), ışıksız. Commit **`61c0de972`**: bayraklar yalnızca
  ışıklı sayfada YouTube'un değeri (`PageAmbientColors.isShownPageLit()`: son browse id'nin sayfası, `navigatingAway` değil; arama
  sonuçlarında NONE), diğer sayfalarda false. Debug log "Transparent top bar:". Test APK run 47577855740 (#204).
- Test #204: ana sayfa/kanal tamam, "Siz" sürüyor; logda "Siz"de bayraklar false (ayar kapalıyla aynı), sebep bayrak değil. Bulunan:
  `hideStatusBarScrims` ana sayfada `MainCollapsingToolbarLayout.h` (durum çubuğu scrim'i, activity düzeyinde) alfasını 0 yapıp
  ışıksız sayfada geri vermiyordu. Commit **`59901a68b`** (PR 2 dalında ayrı, teşhis logu PR'dan önce çıkacak): gizlenen scrim'ler
  (`hiddenScrims`) ışıksız sayfada asıl alfalarına dönüyor; "Page ambient colors unlit top:" (1,5 ve 6 sn sonra durum çubuğu rengi,
  decor, `global_status_bar_view`, y=60'taki geniş arka planlar). Test APK run 47581713276 (#205).
- Test #205: "Siz" açılışta doğru; kaydırınca durum çubuğu saydam kalıyor. Log: scrim'ler hiç gizlenmemiş (renkleri alfa 0), asıl sebep
  `global_status_bar_view`: YouTube kaydırınca asıl ColorDrawable'ı ff0f0f0f yapıyor ama görünüm yeniden çizilmiyor, çünkü
  `setBackground(sarmalayıcı)` eski arka planın callback'ini null yapıyor (sarmalayıcı kendini callback yapmıştı). PR 2 tek commit
  **`a23a9fd01`**: `keepCallback` (PageLight, ColorLight, ToolbarLight `draw`'da asıl drawable'ın callback'i yeniden sarmalayıcı),
  scrim geri yükleme ve teşhis logları çıkarıldı. #206 derlenmedi (`keepCallback` parametresi `Drawable`, `Drawable.Callback`
  olmalıydı); tek commit **`055ef082d`**, test APK run 47591272935 (#207) yeşil. Shorts'taki `BarLight` aynı desende, onaylı olduğu
  için dokunulmadı.
- Test #207: "Siz" onaylandı. Abonelikler'den kanala gidip dönünce kanal çubuğu (Litho dolgusu, host `hfg`) koyu kalıyordu: kanal
  sayfasında dolgu asıl rengine dönüyor ama `lithoPending`'e girmiyordu. Commit **`d971db920`** (tek commit): sayfa dışındaki geniş
  dolgular bekletiliyor, bekleyenler yalnızca kendi sayfası gösterilince yeniden seçiliyor. Test APK run 47619864971 (#208) yeşil.
- Test #208: dönüşte sorun yok; kanala giderken bir an koyu (geçişte kanal sayfası güncel olunca abonelik dolgusu hemen asıl rengine
  dönüyordu). Commit **`91b447d39`** (tek commit): başka bir ışıklı sayfanın içindeki dolgu o sayfa görünürken saydam kalıyor
  (`isInsideOtherPage`). Test APK run 47622133905 (#209) yeşil.
- Test #209: Abonelikler'de kanal çubuğundan bir kanala (süzülmüş sayfa, "Visit channel") ve başka sayfalardan kanala geçerken
  ışık bir an kayboluyor (ekran görüntüsü: üst çubuk ışıklı, sayfa koyu). Log dosyası yüklemeye gelmedi. **PR 1 birleşti: upstream
  PR 5946** (`426d58daf`, bakımcı `ShortsAmbientColors`'ı düzenledi, Android 8 kontrolleri kaldırıldı: minSdk 26). PR 2 yeni upstream
  `dev` `0e58dd41c`→ güncel uca (`ac23f9aa4`) tek commit **`f8998a4b7`** olarak taşındı (çakışmalar: `Settings.java`,
  `ShortsAmbientColors.java`; `isAvailable()` çıkarıldı). Düzeltme: ışıklı bir sayfadan ışıklı sayfaya geçişte eski sayfa, yeni sayfa
  ışığıyla durana kadar (konumu iki karede aynı, en çok 600 ms) parlamaya devam ediyor (`handoverFragmentRef`); o sürede iki sayfa
  da kendi altına sayfa rengi çiziyor (ışıklar üst üste binmesin). Debug log "Page ambient colors handover from: / ended".
  Test APK yt-morphe run 47624409679 (#210). Karşılaştırma bağlantısı hazır (test onaylanınca kullanılacak).
- Test #210 (log): devir her geçişte hemen bitiyordu (yeni sayfa görünmeden iki karede aynı konumda çiziliyor), Abonelikler'in kanal
  çubuğu + çip satırı geçişte yine koyu. Commit **`74c783b40`** (tek commit): devir eski sayfa görünür kaldıkça sürüyor (100 ms'de bir
  `isShown`, en çok 1,5 sn). PR temizliği aynı commit'te: tüm debug loglar, hiç alan bulamayan `wrapAppBar`, fragment alanlarından
  görünüm arama ve yeniden denemeler (`onCreateView` kancası hep çalışıyor), FQN'ler, gereksiz importlar. Test APK run 47631032512 (#211).
- #211 derlenmedi: `wrapAppBar` silinirken bir `}` artık kaldı. #212 de derlenmedi: `makeOpaqueToolbar(view, null)` çağrısı
  eski parametreyle kalmıştı. Tek commit **`c4031cb42`**, test APK run 47632700126 (#213).
- Test #213: Abonelikler'den kanala geçişte kararma sürüyor (dokunur dokunmaz). Tahmin: dokununca kanal çubuğu yeniden çiziliyor,
  Litho rengi yeniden soruluyor; o an kanal sayfası güncel olduğu için `getLithoColor` Abonelikler dolgusunu opak yapıyordu
  (`isInsideOtherPage` yalnızca `updateLithoDrawables`'taydı). Tek commit **`dff9c5677`**: `getLithoColor`'da da başka ışıklı,
  görünür sayfanın geniş dolgusu saydam. Test APK run 47634964606 (#214). Kullanıcı: düzelmezse böyle gönderilecek.
- Test #214: tam düzelmedi, kullanıcı kararı PR açılacak. Upstream v2.6.0-dev.2 (`2099c8efd`) çıktı, dal çakışmasız taşındı: tek commit
  **`bf97211e8`**; gereksiz kod taraması temiz (debug log, kullanılmayan alan/metot/import yok; javac kontrolü temiz). Test APK run
  47648453477 (#215). Karşılaştırma bağlantısı verildi (açıklamada bilinen sorun olarak Abonelikler kanal çubuğundan geçişte kısa
  kararma), PR'ı kullanıcı açacak.
- **PR açıldı (2026-12-06): upstream PR 5968** (dal `feat/interface-ambient-colors`, `bf97211e8`), bakımcı incelemesi bekleniyor.
  Dala bakımcı push ederse yerel commit'ten önce `origin`'den çekilir.
- **Bakımcı dalı düzenledi (2026-12-06):** bizim commit yeni `dev`'e taşındı (`a3200bbbe`) + `5e5f24ed3` "refactor: Simplify
  Interface ambient colors" (ayar Ambient mode ekranında, ThemePatch tercih düzeni geri alındı, yeniden başlatma gerekiyor,
  kancalar `addBrowsePageHook`/`addBrowseViewHook(page, view)`, satır içi önizleme videosunun üstüne ışık çizilmiyor).
  Dersler kalıcı notlarda. Fork'a yanlışlıkla açılmış PR (`feat/interface-ambient-colors` → fork `main`, ilgisiz
  "VideoInformation" başlığı) birleştirilmeden kapatıldı. Bakımcının hâliyle test APK yt-morphe run 47674782379 (#216).
  Dala bizden push yok (temizliği bakımcı yaptı); test sorun gösterirse ayrı küçük commit, önce `origin`'den çekilerek.

### 2026-11-28: Shorts sağ kenarına Temiz ekran ve İndir düğmeleri

- **İstek:** Shorts menüsündeki "Temiz ekran" ve İndir, sağdaki eylem düğmelerinin üstünde düğme olsun.
- **APK (21.47.483):** "Temiz ekran" YouTube'un clear mode'u, metni sunucudan geliyor. Menü komutu
  `ReelWatchFragment.ad(state)` çağırıyor (`$ReelSequenceControllerStateKey` sınıfı); denetleyici
  `shorts_clear_mode_global_key`, durum enum'u `REEL_CONTENT_CLEAR_MODE_STATE_ACTIVE`. Çıkış düğmesi
  `reel_clear_mode_exit_button` (YouTube'un kendi düğmesi).
- **Commit `0515ff062`** (dal `ccr-57f7d188-r8lymm`, upstream `dev` `13e64613f` / v2.5.0-dev.3 üzerinde): yeni yama
  "Shorts action buttons", ayarlar `morphe_shorts_clear_screen_button` ve `morphe_shorts_download_action_button`
  (Shorts ekranı, varsayılan açık). Fragment'a `patch_enterClearScreen` eklenip `ad(ACTIVE)` çağrılıyor, fragment
  `r_fs` metodundan alınıyor. Düğmeler `reel_player_overlay_container` üstünde yerel görünüm; en üstteki eylem düğmesi
  geometriden bulunuyor (sağ kenar, dar, en az 3 tane), onun üstüne yerleşip görünürlüğünü/alfasını izliyor.
  Clear mode bulunamazsa (eski sürüm) yalnızca indirme düğmesi. Debug log: "Shorts top action button:",
  "Shorts action buttons not found", "Turning on the clear screen".
- Test APK yt-morphe run 46198619949 (#164, Amoled, `morphe=RAMiK4/morphe-patches@ccr-57f7d188-r8lymm`); yerelde
  derlenmedi, derleme hatası olursa o çalıştırmada görünür. Cihaz denemesi bekleniyor.
- Test #164: kullanıcı iki düğmeyi de onayladı. İstekler: düğmeler en altta Ses düğmesinin üstünde olsun
  (Paylaş, Remix, İndir, Temiz, Ses); etiketsiz eylem düğmeleri (beğeni ve yorum sayısı kalsın).
- **Commit `37cf5e596`:** sütun Ses düğmesi ile üstündeki düğme arasına giriyor, diğer düğmeler sütun yüksekliği kadar
  `translationY` ile yukarı kayıyor (uygulama değiştirirse yeniden; gizlenince geri alınıyor). En alttaki bulunan düğme
  Ses sayılıyor (Ses düğmesi olmayan Shorts'ta sütun son düğmenin üstüne girer). Yeni ayar
  `morphe_shorts_hide_action_button_labels` (varsayılan kapalı, yeniden başlatma): `hookLithoSpannableString` ile yolu
  `shorts_action_bar.e`/`reel_action_bar.e` olan rakamsız metinler boşaltılıyor; bizim düğmelerin etiketi de yok.
  Debug log: "Shorts action buttons: N ...", "Hiding Shorts action button label:". Test APK yt-morphe run 46201071088 (#165).
- Test #165: etiket gizleme çalışıyor (yol `reel_action_bar.eml|...|reel_action_button.eml|...|TextType`). Sorun: tek tek
  yukarı kaydırılan beğeni/yorum kabın sınırı dışında kırpılıyor (düğmeler 224x210 px, beğeni y=1169).
  İstekler: İndir üstte, Temiz altta; etiket "Temiz" (İngilizce kaynak "Clear", TR Crowdin'den); ayarlar Shorts oynatıcı ekranında.
- **Commit `3974a71ab`:** düğmelerin ortak dar ebeveyninin `setTop`'u sütun yüksekliği kadar yukarı alınıyor (düğmeler
  sınır içinde kalıyor, dokunma çalışıyor), Ses düğmesinin ebeveyn altındaki çocuğu `translationY` ile geri iniyor;
  her taramada (250 ms) önce geri alınıp ölçülüyor. Dar ebeveyn yoksa sütun en üstteki düğmenin üstüne. Ayarlar
  `addShortsPlayerPreferences`. Debug log: "Shorts action buttons container:". Test APK run 46204087604 (#166).
- Test #166: hâlâ kesik. Log: kap `ComponentHost` 224x1274 y=1169, ebeveyni Litho görünümü `hfg` 1260x1274 da
  y=1169'dan başlıyor, yani yukarı taşan her şeyi o kırpıyor (kanal adı/başlık da onda; oynatmak riskli). Kullanıcının
  önerisiyle düğmeler Beğeni'nin üstünde. Ayarlar Shorts oynatıcı ekranında (onaylandı).
- **Commit `1f97f9679`:** sütun en üstteki düğmenin üstünde (İndir, Temiz, Beğeni, ...). Etiketsiz modda düğmelerin kap
  altındaki çocukları Ses düğmesine doğru aşağı (kırpılmayan yön) `translationY` ile eşit aralıkla (50 dp) sıkışıyor,
  bizim hücreler de 50 dp. Test APK run 46206182986 (#167).
- #167 derlenmedi (iki denemede de): `Column.labelessPitch` alanı bildirilmemişti. Commit `b9533614f` alanı ekliyor.
  Test APK run 46206915769 (#168).
- Test #168: çalışıyor. İstek: düğmeler sağ üstte "⋯" menüsünün altında, sıra Temiz, İndir; duraklatınca çıkan üst sekmeleri
  (Abonelikler, Canlı, Trendler) gizleme seçeneği. Sekmeler sunucudan geliyor (APK'da yok); mevcut "Duraklama katmanı
  düğmelerini gizle" (`shorts_paused_state`, `lens_paused_state`) muhtemelen kapsıyor, kullanıcı deneyecek, yeni ayar eklenmedi.
- **Commit `11def3731`:** pencerede sağ üstteki en üst küçük tıklanabilir görünüm (üst %20, sağ kenara 40 dp, 24-80 dp)
  "⋯" sayılıyor; sütun onun altında, altındaki geniş satırlar (sekmeler, genişliğin %60'ı, ≤80 dp) görünürken onların
  altında. Bulunamazsa eski yer (Beğeni'nin üstü). Debug log: "Shorts header button: ... row: ...". Test APK run 46228570159 (#169).
- **Kullanıcı onayladı (2026-11-29):** düğmeler doğru yerde; "Duraklama katmanı düğmelerini gizle" üst sekmeleri de gizliyor.
  Temizlik (tanı logları çıktı, açıklamalar yeni yere göre), etiket gizleme varsayılan açık. İki ayrı PR (karar: varsayılan
  değişikliği yeni yamayı bekletmesin): **`feat/shorts-action-buttons`** (`a8109a713`, tek commit) ve
  **`fix/shorts-paused-overlay-default`** (`3a1cd00bc`, `morphe_hide_shorts_paused_overlay_buttons` varsayılan açık), ikisi de
  upstream `dev` `80f568941` üzerinde. PR dalı test derlemesi #170 başlatıldı. Karşılaştırma bağlantıları verildi, PR'ları kullanıcı açacak.
  Çalışma dalı `ccr-57f7d188-r8lymm` geçmiş olarak duruyor.
- **Kullanıcı kararı (2026-11-29): tek PR.** Varsayılan değişikliği `feat/shorts-action-buttons`'a ikinci commit olarak
  eklendi (`22844e1f8`, force-push yok), açıklamada bir paragrafla belirtildi. `fix/shorts-paused-overlay-default` gereksiz.
- Kullanıcı force-push izni verdi: dal tek commit **`a7e0dbbf3`** (upstream `dev` `80f568941` üzerinde). Bağlantı aynı.

### 2026-11-25: Glass menus pil tasarrufu, açılış geçişi, bildirimler menüsü

- **Test ortamı (kullanıcı kararı, 2026-11-25):** Morphe yama testleri artık **Amoled `app.morphe.android.youtube`**
  varyantında; RLX testleri Original BBK'da kalıyor. `RAMiK4/yt-morphe` `release.yml`'e `morphe` girdisi eklendi
  (yt-morphe PR 44-47, birleşti): `morphe=RAMiK4/morphe-patches@<dal>`, `publish` kapalı; seçenek dosyası verilmeden
  Morphe'nin varsayılan yamaları (Manager gibi), ek/extras yok, yalnızca Amoled. `rlx` girdisi bu modda kullanılmıyor. Fork'ta Actions hâlâ kapalı (derleme kontrolü çalışmıyor).
- **Dal `claude/morphe-patches-glass-blur-95z7ct`** (`afc5360a3`, upstream `dev` `e09ea081d` üzerinde):
  pil tasarrufunda sistem pencere bulanıklığını kapatıyor (menü %92 opak oluyordu); Android 14+'da menü arkadaki
  activity penceresini kendisi bulanıklaştırıyor (`GlassMenusPatch.Backdrop`, RenderNode + RenderEffect, karartma
  dahil; video/diğer pencereler girmez). Açılış geçişi için bulanıklık durumu bağlanırken `isCrossWindowBlurEnabled()`
  ile hemen alınıyor (dinleyici ilk kareden sonra geliyordu). Debug log: "Glass menu blurs the app itself:".
- **Bildirimler menüsü satırları (upstream issue 5179):** upstream `dev`'de zaten düzeltilmiş (`5007bbc63`, dev.11'den
  sonra, henüz sürümde değil); test derlemesine giriyor. Music mini oynatıcı kapak (issue 4799) upstream 5117 ile düzeldi.
- Test APK #157 (run 45579155500): kullanıcı onayladı (pil tasarrufunda cam, açılış geçişi yok, Bildirimler satırları cam).
- **Commit `098eec7f2`:** indirmedeki "Lütfen bekleyin" YouTube'un doğrudan gösterdiği `ProgressDialog`
  (`offline_stream_selection_waiting`, iki metot; DialogFragment değil, kanca ulaşmıyordu):
  `DownloadProgressDialogFingerprint.matchAll()` + `onProgressDialogShown` (pencere arka planı her opak renk olabilir,
  köşe ondan). Log (RLX, öncesi): içerik değişirken panel bir kare boş kalıp cam tüm sheet'e yayılıyordu
  (insets 0,0,0,0); panel boşken eski konum korunuyor. Test APK #158 (run 45595209289), cihaz denemesi bekleniyor.
- **Varsayılan ayarlar:** Amoled'de RLX kodu yok; RLX `rlx/defaults.json`'dan Morphe'de olanlar (126, saf siyah/beyaz,
  RLX logo/ad/renk ve Yandex VOT hariç) yt-morphe `morphe-test/settings.json` (PR 48), kullanıcı içe aktaracak.
- Test #158: "Lütfen bekleyin" kısmen cam (tema arka planları siyah kalmıştı). Commit `8193fed11`: progress dialog'da
  içerideki ve içerik ile decor arasındaki tüm opak dolgular gizleniyor (`hideAllFills`); ayarın "pil tasarrufu" onay
  penceresi kaldırıldı (Android 14+'da artık doğru değil). Test APK #159 (run 45611154919), cihazda denenmedi.
- **Upstream PR dalı `fix/glass-menus-battery-saver`** (`2a62a1add`, tek commit, upstream `dev` `8822fdf13` üzerinde).
  Karşılaştırma bağlantısı verildi, PR'ı kullanıcı açacak.

### 2026-11-21: Glass menus (upstream PR 5107) alttaki menülerde üstte fazla boşluk

- **Sorun (kullanıcı ekran görüntüleri):** cam, `design_bottom_sheet`'in tamamına çiziliyor; asıl panel onun içinde
  üstte ve yanlarda boşluklu bir dolgu. Camlı menü panelden ~40dp yukarıda başlıyor, yanlarda kenara dayanıyor.
- **Commit `8cddcf096`** (dal `fix/glass-menus-sheet-panel`, PR dalı `feat/glass-menus` `2f8031373` üzerinde; PR dalına
  bakımcı da push ediyor, ona dokunulmadı): yalnızca bottom sheet'te gizlenen menü rengindeki dolguların birleşimi
  panel sayılıyor, cam ve bulanıklık `LayerDrawable` iç boşluklarıyla oraya çiziliyor, outline `tint`'ten, köşe yarıçapı
  en büyük dolgudan. Debug logda "Glass menu panel insets:".
- PR 5107 upstream `dev`'de birleşmiş (`ed52a0dda`). Upstream fix dalı **`fix/glass-menus-sheet-gap`** (`a73d2145b`,
  tek commit, upstream `dev` `ac44b74ff` / v2.4.0-dev.7 üzerinde); `fix/glass-menus-sheet-panel` gereksiz.
- **Test (kullanıcı kararı):** RLX üzerinden. `RAMiK4/yt-morphe` `release.yml` artık yalnızca `rlx` (Ramik4/rlx-patches
  dal/etiket) ve `publish` alıyor; fork'ta Actions kapalı. RLX'in Glass menus kodu ayrı (`app.rlx...glassmenus.GlassMenus`,
  `LithoDrawables`), düzeltme uyarlandı: rlx-patches dal `fix/glass-menus-sheet-gap` (`a897fde`), **rlx PR 20**
  Test APK yt-morphe run 44930971486 (#145).
- **Kullanıcı onayladı (2026-11-21).** rlx PR 20 `main`'e birleştirildi (squash `6b813a6`). Upstream için karşılaştırma
  bağlantısı verildi (dal `fix/glass-menus-sheet-gap`), PR'ı kullanıcı açacak.
- **Upstream PR 5128 açıldı.** Çakışma: upstream "YouTube Music Glass menus" (5123) kodu
  `extensions/shared-youtube/.../shared/patches/glassmenus`'a taşıdı. Upstream `dev` dala merge edildi (force-push yok,
  git yeniden adlandırmayı kendisi çözdü), değişiklik yeni dosyada; artık Music'in alttaki menülerini de etkiliyor.
- **Music testi ve yorum kutusunda titreme (2026-11-21):** yorum yazarken cam her harfte opak olup geri geliyor.
  Tahmin: Litho her harfte yeni dolgu bağlıyor, dolgular yalnızca 150 ms'de bir taranıyordu. Düzeltme (henüz Morphe
  dalında değil): `LithoFills.changes()` sayacı ve `OnGlobalLayoutListener`; yeni dolgu ya da yerleşim olunca aynı
  karede taranıyor. Test için rlx-patches dal **`test/music-glass-menus`** (`main`'e girmez): RLX'in kendi YouTube Glass
  menus'u silindi, Morphe 5107 + 5123 + 5128 + titreme düzeltmesi uygulandı (RLX Morphe dev.6'da, sığ klonda merge 166
  çakışma verdi). Test APK'ları: yt-music-morphe run 44937607673 (#35), yt-morphe run 44937610296 (#146);
  derleme rlx Build run 44937605077. Onaylanırsa titreme düzeltmesi upstream için ayrı dal olacak.
- **Kullanıcı onayladı (2026-11-21):** YouTube'da titreme yok, Music'te Glass menus sorunsuz. Upstream titreme dalı
  **`fix/glass-menus-litho-flicker`** (`cd16dac28`, tek commit, upstream `dev` `d214a06f2` üzerinde; 5128 ile birlikte
  çakışmasız). Karşılaştırma bağlantısı verildi, PR'ı kullanıcı açacak. RLX'in kendi kodu için yalnızca yerleşim
  dinleyicili uyarlama: rlx dal `fix/glass-menus-flicker` (`8d30b36a`), **rlx PR 21** (cihazda denenmedi, onaysız
  birleştirilmez), test APK yt-morphe run 44940099606 (#147). `test/music-glass-menus` yalnızca testti, gereksiz.
- **Başlıklar (2026-11-21):** iki PR'ın başlığı `fix(YouTube & YouTube Music - Glass menus): ...` olarak verildi
  (5128'i kullanıcı düzenliyor). Upstream tarafı kullanıcıda.
- **rlx PR 21 birleştirildi (2026-11-21, squash `f232b3b`):** kullanıcı cihazda denemeden birleştirmeyi istedi (derleme
  ve test APK #147 yeşil). RLX hâlâ kendi Glass menus'unu taşıyor; Morphe dev.7+ ile eşitlenirken Morphe'nin Glass
  menus'u (YouTube + Music) gelecek, iki yama çakışacak: o zaman RLX'inki kaldırılıp Morphe'ninki kullanılmalı
  (`test/music-glass-menus` bu birleşimin denenmiş hâli; RLX'in TR metinleri Crowdin'den gelmeyene kadar eksik kalır).

### 2026-11-18: Cam navigasyon çubuğu alt boşluk ve kenar çizgisi ayarları

- **İstek (kullanıcıların özellik istekleri):** kapsül ile sistem gezinme alanı arasına ayarlanabilir alt boşluk
  (iOS gibi yüzen çubuk); kapsülün beyaz kenar çizgisini kapatma ayarı. Aşağı kaydırınca gizlenme zaten YouTube'un
  kendi davranışı (20.31+), "Disable auto-hide navigation bar" açıksa gizlenmez: kod değişikliği yok.
- **Commit `e1cc84cc0`** (dal `feat/glass-bar-margin-edge`, upstream `dev` `f0014c44e` üzerinde): yeni ayarlar
  `morphe_navigation_bar_glass_edge` (varsayılan açık; kapalıyken `GlassCapsuleDrawable` rimScale 0, önizleme dahil)
  ve `morphe_navigation_bar_glass_bottom_margin` (0-48 dp, adım 2, varsayılan 0). Boşluk
  `YouTubeGlassNavigationBar.getFloatingRoom`'da odaya ekleniyor; padding birden çok yerden yeniden verildiği için
  son üretilen odalar tutuluyor, aynı değer gelince tekrar eklenmiyor. Kapsülün odaya uzanması boşluk kadar azaltıldı.
  Kullanıcı test APK ile ikisini de onayladı. Karşılaştırma bağlantısı verildi (upstream issue 4796 ve 4843'ü kapatıyor),
  **PR açıldı: upstream PR 4975**.
- **Hata (kullanıcı, 2026-11-18):** boşluk açıkken 3 tuşlu gezinmede ve görünür jest çubuğunda kapsül aşağıya,
  sistem alanına uzuyor. Log: çubuğun alanındaki oda (147/63) uygulamanın yüksekliğine ekleniyor, padding ise boşlukla
  (231) veya ön çizimde `getFloatingRoom(0)` ile 203 oluyor; `getAppRoom` padding'e göre "görülen oda"yı bulamayıp 0
  dönüyor, padding'in tamamı yüksekliğe ikinci kez ekleniyor. İlk padding çubuğun yüksekliği 0 iken ham geliyor
  (`isHorizontalBottomBar` false). Commit `aef4c1fd3`: boşluk açıkken `getAppRoom` uygulamanın alanını
  (`patch_getSystemButtonsRoom`) kullanıyor; ön çizimde ham padding'e boşluk ekleniyor (`getFloatingRoom(room)`).
  Test APK (yt-morphe, `official_only`) ve derleme kontrolü başlatıldı, kullanıcı denemesi bekleniyor.
  İşe yaramadı: loglarda alan hep 0 (yükseklik 462 = 168 + 147 + 147). Commit `9e3be1311`: uygulamanın odası
  ölçülen yükseklikten (`height - baseHeight`) tanınıyor, padding'e eşitse veya `max(oda, 10dp) + boşluk`'a eşitse
  (`isAppRoom`); boşluk açıkken `getAppRoom` görülen odayı döndürüyor. Yeni test APK ve derleme kontrolü başlatıldı.
- **Kullanıcı onayladı (2026-11-18).** PR 4975 bu arada upstream'de birleşmişti (`96b7181d8`), düzeltme ayrı PR:
  dal **`fix/glass-bar-bottom-margin-room`** (`a5e186eb9`, tek commit, upstream `dev` `7014677db` / v2.4.0-dev.2 üzerinde,
  dosya test edilen sürümle aynı). Derleme kontrolü başlatıldı, karşılaştırma bağlantısı verildi, PR'ı kullanıcı açacak.

### 2026-11-18: Gönderi çevirisi metni orijinalden küçük

- **Sebep (tahmin, koddan):** `PostTranslatePatch.createTranslationText` yalnızca tüm metni kaplayan span'ları
  kopyalıyor; bağlantılı/çok parçalı metinlerde boyut her parçanın span'ında, paint'te değil. Çeviri paint'in küçük
  boyutuyla çiziliyor. Kullanıcı "+2px" istedi; sabit büyütme yerine orijinalin boyutu kullanılıyor.
- **Commit `9025fa02c`** (dal `fix/post-translate-text-size`, upstream `dev` `f0014c44e` üzerinde): rengin yanında
  ilk harfin boyut/yazı tipi span'ları (`MetricAffectingSpan`) da kopyalanıyor. Debug logda "Translation text spans:".
  Kullanıcı test APK ile onayladı (çeviri orijinalle aynı boyutta). **PR açıldı: upstream PR 4972**.

### 2026-11-18: Akış önizlemesinde rozetler ve Daha sonra izle düğmesi kalsın

- **İstek:** akışta önizleme oynarken izlenme ve beğeni rozetleri ile Daha sonra izle düğmesi görünmüyor; kalmalı.
- **Sebep:** üçü de `FeedVideoCardsPatch.isCardPlayingInline` iken bilinçli gizleniyordu. Satır içi oynatıcı listenin
  altında, kart onu küçük resimden gösteriyor (`FeedCardLayoutPatch` yorumu), yani kart overlay'i oynatıcının üstünde.
- **Commit `047e9dcd0`** (dal `feat/feed-badges-inline-preview`, upstream `dev` `f0014c44e` üzerinde): rozetler
  önizlemede yerinde kalıyor; düğmeler (Daha sonra izle, sıra) oynatıcının sağ üstteki sessiz düğmesinden kaçmak için
  sol üst köşeye, beğeni sayıları sol üstteyse (`FeedEngagementCountsPatch.isAtTopLeft`) sessiz düğmesinin altına
  iniyor; dokunma da önizlemede çalışıyor. Kullanıcı test APK ile onayladı (sol üstte düğme, sağda ses + CC).
  Commit `18a25ffef`: "Top left vertical" modunda düğmeler ses düğmesinin altına değil (CC'ye çarpıyordu) ses/CC
  sütununun soluna. Beğeni oranı ayarı zaten varsayılan kapalı. Force-push izni yok, dalda 2 commit. PR karşılaştırma
  bağlantısı verildi. **PR açıldı: upstream PR 4973**.

### 2026-11-18: Gizli modda navigasyon çubuğu yok, cam çubuk açık (upstream issue 4907)

- **Bildirim:** cam çubuk açıkken gizli modda (incognito) navigasyon çubuğu görünmüyor (GmsCore); root'lu sürümde
  az görünüyor, normal moda dönünce de YouTube yeniden başlatılana kadar bozuk kalıyor.
- **APK (21.45.82, androguard):** `bottom_bar_container`, "bottom_bar_refactor" düzenlerinde FrameLayout, diğerlerinde
  LinearLayout. `slim_status_bar` (gravity bottom) `Lawhp` ile `addView` ediliyor, kapta LayoutTransition var.
  `Lkhn.e()` çubuğa `bottomMargin = gizli mod çubuğu yüksekliği × görünme oranı`, yükseklik `(1-h)×(b+d)`, alt boşluk
  `d` (sistem çubuğu), translationY veriyor; gizli mod çubuğuna alt boşluk `d` ve translationY `d - f×d`. Bizim
  `setSlimStatusBarRoom` (eski LinearLayout düzenine göre) aynı boşlukları ikinci kez değiştiriyor: şüpheli.
- **Dal `fix/glass-bar-incognito`** (`83e170f67`, upstream `dev` `f0014c44e` üzerinde): yalnızca teşhis, debug logda
  "Slim status bar layout:" satırı (kap türü, iki çubuğun konum/yükseklik/margin/padding/translation değerleri).
  Test APK (yt-morphe, `official_only`) ve derleme kontrolü başlatıldı. Kullanıcı gizli moda girip çıkarak log alacak.
- **Log (kullanıcı, jest çubuğu gizli, sistem boşluğu 0):** FrameLayout kap; gizli mod açılınca çubuk 203→168 (yüzer
  35 px kayboluyor), sonra üst boşluk kare kare 0→132'ye çıkıyor (tuş içeriği kapsülden taşıyor). Sebep:
  `watchSlimStatusBar` oda 0 iken de `setAppRoom(35)` ve `patch_setSystemButtonsRoom(35)` yapıyor; yüzer boşluk
  "uygulamanın eklediği" sayılıp `getAddedRoom` 0 dönüyor, uygulama yeniden başlayana kadar kalıyor.
- **Commit `73bfd2d4d`:** oda 0 ise taşıma yapılmıyor (`if (room <= 0) return;`). Test APK ve derleme kontrolü başlatıldı.
  Düzelirse PR için teşhis log commit'i çıkarılıp tek commit'e indirilecek.
- **Kullanıcı onayladı (2026-11-18):** gizli moda girip çıkınca cam çubuk sorunsuz. PR dalı **`fix/glass-bar-incognito-room`**
  (`213f6819d`, tek commit, teşhis logu yok, upstream `dev` `f0014c44e` üzerinde); `fix/glass-bar-incognito` çalışma
  dalı. Karşılaştırma bağlantısı verildi. **PR açıldı: upstream PR 4971**.

### 2026-11-15: YouTube cam navigasyon çubuğu bulanık değil (upstream issue 4831)

- **Bildirim:** YouTube **21.46.520 Beta** (desteklenen en yeni 21.45.82), log yok, HyperOS ekran görüntüsü: kapsülün
  içi koyu ve opak, arkadaki sayfa görünmüyor (kapsülün dışında görünüyor); opaklık %50, yuvarlak çubuk açık.
- **Koddan:** YouTube çubuğu kendi bulanıklığını çizmiyor, uygulamanın translucent navigasyon çubuğu bulanık arka
  planını kapsüle kırpıyor (`setAppBackground`); bulanıklık yalnızca Android 14+ ve donanım hızlandırmalı
  (`NavigationBarPatch.useNavigationBarBlur`), Navigation bar style Transparent/Opaque'ta yok. Android 12/13'te
  bilinçli kapalı (oynatıcı sürüklenirken çökme).
- **Durum:** kod değişikliği yok; issue sahibinden Android sürümü, Navigation bar style ve debug log istenecek
  ("Glass navigation bar", "translucent background", "blur tint alpha" satırları). 21.45.82 ile de denemesi istenecek.

### 2026-11-15: YT Music 9.30.53'te cam navigasyon çubuğu ve mini oynatıcı bozuk (upstream issue 4799)

- **Bildirim:** YT Music 9.30.53; issue'da yalnızca ekran görüntüleri (proxy'de 403) ve 3 yorum (okunamadı). Kullanıcının
  ilettiği debug logda çubuk uygulanıyor (yükseklik 184, sistem boşluğu 46, kapsül 143), hata yok.
- **Sebep (koddan):** cam çubuk ve mini oynatıcı uygulamanın floating miniplayer'ına göre yerleşiyor; yama onu
  (`FloatingMiniplayerFeatureFlagFingerprint`, bayrak 45823962) ve yan boşluğunu yalnızca 9.39+'da açıyor. 9.30.53'te
  mini oynatıcı tam genişlik/yerleşik kalıyor. 9.30.53 APK'sı elde yok, bayrağın orada olup olmadığı doğrulanmadı.
- **Commit `2b23a8890`** (dal `fix/music-glass-bar`, upstream `dev` `57b14fca2` üzerinde): 9.39 öncesinde cam
  ayarları eklenmiyor, `MusicGlassNavigationBar.isGlassSupported()` yalnızca 9.39+'da `true` döndürülüyor (önceden
  kaydedilmiş ayar kullanılmıyor; `ChangeMiniplayerColorPatch` da bu kontrolü kullanıyor). Derleme kontrolü başlatıldı.
  Kullanıcıya issue ekran görüntülerinde ne göründüğü soruldu.
- **Ekran görüntüleri (issue sahibi, Android 13, 2.3.0-dev.3):** her iki opaklık %0. Cam çubuk düzgün görünüyor;
  mini oynatıcı kartı yanlardan içeride ama **kapak resmi yok** (sol taraf boş) ve kart opak (Android 13'te bulanıklık
  yok, sayfa rengiyle dolduruluyor: tasarım gereği). Tahmin: 9.30'da kapak mini oynatıcının altında çiziliyor, kart
  örtüyor (doğrulanmadı). Commit `9cb462437`: kısıtlama yalnızca cam mini oynatıcıda
  (`isMiniplayerGlassSupported`), cam çubuk her sürümde açık. Derleme kontrolü run 43701442271 (ilk commit) yeşil,
  ikinci commit için yeniden başlatıldı. Issue sahibine sorulacak: cam mini oynatıcı kapalıyken kapak görünüyor mu,
  9.45/9.46'da sorun sürüyor mu.

### 2026-11-15: Gönderilerde indirme düğmesi yok, Morphe dili YouTube dilinden farklı (upstream issue 4660)

- **Sebep (issue sahibinin debug logu):** öğeler kaydediliyor ("Post element ... with N images"), ama
  `Share button labels: [Share]`: Morphe dili İngilizce, cihaz/YouTube dili Hindi (`hi_IN`). Share düğmesinin
  açıklaması sunucudan YouTube dilinde geliyor, yama yalnızca Morphe dilindeki etiketlerle arıyordu; düğme bulunmayınca
  indirme düğmesi çizilmiyor. Seyrek olması bundan (iki dilin farklı olması gerekiyor).
- **Commit `22e3ec674`** (dal `fix/post-image-download-language`, upstream `dev` `8c40810e7` üzerinde): etiketler
  Morphe dili, YouTube görünümlerinin dili, `Locale.getDefault()` ve cihaz dillerinde okunuyor
  (`ResourceUtils.getStringByLocale` / `getSystemStringByLocale`), diller değişince yenileniyor. Debug logda dillerle
  birlikte yazılıyor. Derleme kontrolü run 43697474115 yeşil.
- **Test:** kullanıcı dilleri farklı yapınca sorunu kendinde de gördü. Test APK yt-morphe run 43698407768 (#120,
  `official_only`) işe yaramadı: log `Share button labels: [Поделиться] languages: [tr_TR]` (YouTube Türkçe, Morphe
  Rusça); `ResourceUtils.getStringByLocale` Morphe dilini döndürüyor. Commit `0d84bd20d`: etiketler görünümün
  context'inden `createConfigurationContext` ile her dilde okunuyor. Test APK run 43699419411 (#121): kullanıcı
  onayladı. Force-push izni olmadığından tek commit yeni dalda: **`fix/post-image-share-label`** (`26618e3a0`, upstream
  `dev` `a04b05c6c` üzerinde); `fix/post-image-download-language` geçmiş olarak duruyor. Karşılaştırma bağlantısı
  verildi, PR'ı kullanıcı açacak.

### 2026-11-15: Canlı yayından sonra Shorts menüsünde Hız yok (upstream issue 4759)

- **Gerçek sebep (issue sahibinin debug logu):** canlı yayının sohbet paneli `live-chat-item-section` iki kez açılıp
  (`EngagementPanel.open`) bir kez kapanıyor; kuyrukta bir kopyası kalıyor. `FlyoutUtils.isShortsPlayerMenu`
  `EngagementPanel.getLastOpenedPanelId() != null` ise menüyü panel içi menü sayıyor, Shorts eklerini (Hız) koymuyor.
  Yeniden başlatınca kuyruk boşalıyor. Logda Shorts'ta `isLiveStream` doğru şekilde false: ilk iki deneme yanlış izdi.
- **Dal `fix/shorts-speed-live-chat`** (`b779a5086`, tek commit, upstream `dev` `197969bc9` üzerinde):
  `EngagementPanel.open` aynı paneli kuyruktan çıkarıp sona ekliyor. Build pull request #156 (run 43743477562),
  test APK yt-morphe #122 (run 43743480681).
- **Kullanıcının logu (2026-11-15):** sorun onda da var. Sohbet iki kez açılıyor, canlı yayın mini oynatıcıya alınıp
  Shorts açılınca kapanış hiç kaydedilmiyor: yalnızca tekilleştirme yetmez. Commit `6f5fa8f2c`: `EngagementPanel` panelleri
  Shorts oynatıcısında açılıp açılmadığıyla tutuyor, yeni `getLastOpenedShortsPanelId()`; `FlyoutUtils.isShortsPlayerMenu`
  ve `ShortsAutoplayPatch` (panel açıkken Short ilerlemiyordu) onu kullanıyor. Build pull request #157 (run 43749276592),
  test APK #123 (run 43749279545). Kullanıcı onayladı ("sorun çözüldü").
- **PR dalı `fix/shorts-live-chat-panel`** (`7c346d5fc`, tek commit, upstream `dev` `b33b2f7e7` üzerinde); çalışma dalları
  `fix/shorts-speed-live-chat` ve `fix/shorts-speed-after-live` gereksiz. Karşılaştırma bağlantısı verildi, PR'ı kullanıcı açacak.
- Eski dal `fix/shorts-speed-after-live` (canlı yayın durumu denemeleri, #149/#150) gereksiz.
- Kullanıcıda sorun oluşmuyor; Shorts varsayılan hızı da canlı yayından sonra korunuyor.

### 2026-11-15: YT Music Beğenilenler'de Oynat düğmesi cam çubuğun altında (upstream issue 4693)

- **Sebep (9.45.51 APK, androguard):** Beğenilenler sayfası düzeninde (CoordinatorLayout, çökebilir başlık) "Oynat"
  düğmesi `extended_floating_action_button` (ExtendedFloatingActionButton, kaydırınca yuvarlak); `MusicGlassNavigationBar`
  yalnızca `floating_action_button`'a alt boşluk ekliyordu.
- **Commit `488dd84c5`** (dal `fix/music-liked-play-button`, upstream `dev` `232f6d076` üzerinde): iki id de aynı alt
  kenar boşluğunu alıyor. Derleme kontrolü ve YT Music test APK (yt-music-morphe run 43670937998, #27; bu depoda
  `official_only` yok, ekler giriyor) yeşil; kullanıcı onayladı ("sorun düzeldi"). Dal zaten tek commit ve upstream `dev` ucunda,
  karşılaştırma bağlantısı verildi, PR'ı kullanıcı açacak.

### 2026-11-15: Kart düzeninde Daha sonra izle düğmesi kenara taşıyor (upstream issue 4802)

- **Durum:** test APK #117 ile kullanıcı onayladı ("sorun düzeldi"). PR dalı **`fix/feed-watch-later-button-card`**
  (`fd3ac21de`, tek commit, upstream `dev` `e0c196358` üzerinde, debug log ve süre yazısından boşluk hesaplayan ilk
  deneme çıkarıldı); çalışma dalı `fix/feed-watch-later-card-offset` geçmiş olarak duruyor. Karşılaştırma bağlantısı
  verildi. **PR açıldı: upstream PR 4854**, bakımcı incelemesi bekleniyor.
- **Sorun:** "Feed card layout" kartlarında küçük resim kartın içinde, düğme ise host'un sağ kenarına göre (8dp)
  konuyordu; süre rozetinden sağda ve üstte kalıyordu.
- **Commit `703ec31bf`** (dal `fix/feed-watch-later-card-offset`, upstream `dev` `b1241c045` üzerinde):
  `FeedVideoActionsPatch.findThumbnailTop` süre rozetinin dikdörtgenini buluyor, küçük resmin yan boşluğunu
  (`VideoCard.thumbnailInset`) ondan hesaplıyor; düğmenin sağ kenarı süre rozetinin sağ kenarıyla aynı, üst kenar
  daralan küçük resim yüksekliğine göre. Normal düzende boşluk 0 (değişiklik yok). Canlı yayınlarda (süre yok) eski konum.
- **Testler:** kullanıcının test APK'sı #116 (`official_only`, dal) değişiklik göstermedi: kart düzeninde süreyi
  muhtemelen küçük resmin tamamını çizen host çiziyor, rozet dikdörtgeni bulunamıyor. Commit `25ddbe512`: önce
  `FeedViewCountPatch.findThumbnailFrame` (RYD satırının kullandığı) ile küçük resim ve süre rozeti bulunuyor; küçük
  resim host'tan darsa üst kenar ondan, sağ kenar süre rozetinden. Debug logda "Watch later button:" satırı.
  Test APK yt-morphe run 43666916936 (#117).
- **Ortam:** `RAMiK4/yt-morphe` `add_repo` ile oturuma eklenebiliyor (YouTube işlerinde yalnızca bu; `yt-music-morphe` yalnızca Music işlerinde. Kullanıcı derlemeleri
  gerektiğinde Claude'un başlatmasını istedi). Test derlemesi: `patches=dev`, `patches_source=RAMiK4/morphe-patches@<dal>`,
  `official_only=true`, `publish=false`.

### 2026-11-14: Abonelikler Shorts rafında menü yok (upstream issue 4814)

- **Bildirim:** YouTube 21.30.216 + v2.3.0-dev.3; Abonelikler'deki Shorts rafında üç nokta ve uzun basma menü açmıyor,
  beğeni/izlenme rozetleri yok. Ana Sayfa'da çalışıyor.
- **İnceleme:** sorun metni `gh api search/issues` ile okunabiliyor; ekler (log, video) proxy'de 403, kullanıcı yüklüyor.
  Gönderilen logda Abonelikler'e hiç girilmemiş (yalnızca `FEwhat_to_watch`), ipucu yok; ProtoNode "Could not decode"
  hataları `RestoreOriginalTitlesPatch` kaynaklı gürültü. Kullanıcıda (21.44, dev.2, klasik ve kart düzeni) menü ve
  uzun basma çalışıyor; rafta rozet yok (yana kaydırmalı raf, tasarım gereği), tam listede var.
- **Sebep (ikinci log, 2026-11-15):** Abonelikler Shorts rafı menüsünde (`FEsubscriptions_shorts`) yalnızca Share, Hide,
  Send feedback var; kullanıcının "Feed flyout menu filter" listesi üçünü de gizliyor (`LayoutComponentsFilter:
  Hiding popup menu item`), menü boş kalıp açılmıyor. Hata değil, ayar; kod değişikliği yok. Filtre öğe başına
  (`hideFlyoutMenuItems`) çağrıldığı için "hepsi gizlenirse menüyü koru" gibi bir düzeltme yamada liste düzeyinde
  değişiklik ister. Rozetler yana kaydırmalı rafta tasarım gereği yok. Kullanıcıya İngilizce yanıt metni verildi.
- **Test:** güncel yamalarla (`patches=dev`, v2.3.0-dev.5, `official_only`) yt-morphe run 43598382159 (#113). Sorun
  çıkarsa dal `fix/subscriptions-shorts-shelf` (upstream `dev` üzerinde, henüz commit yok). Şüpheliler:
  `FeedVideoActionsPatch.onComponentHostTouch`, `FeedCardLayoutPatch` (shorts_video_cell modelini yeniden kuruyor).

### 2026-11-13: YouTube Minimal / Minimal 2 mini oynatıcı cam görünümü

- **Durum (2026-11-13):** kullanıcı son test APK'yı onayladı ("her şey tamam"). PR dalı **`feat/glass-miniplayer`**
  (`27c6c5c7f`, 4 commit tek commit, upstream `dev` `0b0a55802` üzerinde); çalışma dalı `feat/glass-minimal-miniplayer`
  geçmiş olarak duruyor. Açıklamalı karşılaştırma bağlantısı verildi, PR'ı kullanıcı açacak. Sonraki adım: PR numarasını
  kaydetmek, bakımcı incelemesini takip etmek.

- **İstek:** Minimal (ve uygunsa Minimal 2) mini oynatıcı glass navigation bar ile uyumlu, cam görünümünde olsun.
- **Commit `59e8ec132`** (dal `feat/glass-minimal-miniplayer`, upstream `dev` `404f88e1a` üzerinde): yeni ayar
  `morphe_miniplayer_glass` ("Glass miniplayer", varsayılan açık, yalnızca Minimal/Minimal 2 ve cam navigasyon çubuğu
  açıkken). `MinimalMiniplayerPatch`: çubuk kabı `GlassCapsuleDrawable` (opaklık navigasyon çubuğununki, köşe 16dp,
  yandan 12dp boşluk), konum `watch_player`'dan. Minimal: arkadaki sayfa Android 14+ bulanık (`GlassBackdrop`'a çoklu
  görünüm `draw` eklendi, kaptan önce çizilen kardeş görünümler), altında uygulama arka plan rengi; video 6dp içeride,
  köşeleri outline ile yuvarlak (SurfaceView uymazsa köşe düz kalır); düğmeler yarı saydam. Minimal 2: video camın
  arkasında, kare scrim yerine cam (`Host.isOverVideo`, siyah zemin çizmeden koyu stil). Camda YouTube'un kendi
  yuvarlak köşeleri kapalı. Yerleşik (docked) çubukta köşeler düz.
- **Not:** oturum dalı `ccr-e5e0bdae-gtbbhs` yanlışlıkla fork `main` kopyası olarak gönderildi, işle ilgisi yok (silinebilir).
- **Testler:** derleme kontrolü run 43421599110 yeşil. Kullanıcının ilk denemesi `patches_source` boş olduğu için
  upstream dev sürümüyle derlendi (yeni ayar yoktu). Doğru test: youtube-morphe run 43425809757 (#109, `official_only`,
  `patches_source=RAMiK4/morphe-patches@feat/glass-minimal-miniplayer`) yeşil, cihazda deneme bekleniyor.
- **youtube-morphe (artık `RAMiK4/yt-morphe`) dalı `fix/test-build-name-time` (`0af44c4`):** test APK adına `-b<build>`
  eki, artifact içindeki APK'nın saati `LOCAL_TZ` (Europe/Istanbul) yerel saatine göre (zip saati UTC yazıyordu).
  PR 28 ile `main`'e birleşti.
- **Cihaz denemesi (#109):** kullanıcı "çok iyi görünüyor" dedi. İstekler, commit `4910db7d3`: ilerleme çubuğu camın düz
  alt kenarında (köşe yarıçapında kırpılıyor; görünüm şekliyle bulunuyor: player genişliğinde, ≤12dp, alt kenarı
  player'ın altında, debug logda sınıf/id yazılıyor); yatay modda cam çubuk navigasyon kapsülü genişliğinde ve onun
  ortasında (en az 360dp, kapsül yoksa en çok 480dp; `YouTubeGlassNavigationBar.getCapsuleSpanInWindow`); cam opaklık
  varsayılanı her yerde 20 (YouTube navigasyon 50→20, Music mini oynatıcı 25→20). Navigasyon kapsülü köşesi tam
  yarım yükseklik (hap), çubuk 16dp; kullanıcı soruyor. Büyürken/küçülürken kayma sırasında çubuk opak tema rengine
  dönüyor (`barFill`), video köşesi düz: geçiş anı, kullanıcı "normalse sorun yok" dedi.
- **İkinci deneme:** yatay genişlik ve opaklık onaylandı; ilerleme çubuğu hâlâ köşelere taşıyordu (bulunamamıştı).
  Commit `75d41a1cd`: arama tüm pencerede (RecyclerView'lar hariç), ≤24dp, oynatıcının başına/sonuna hizalı ince
  görünümler (iz ve dolgu ayrı olabilir), her çizimden önce yeniden kırpılıyor. Navigasyon kapsülü köşesi yüksekliğin
  %30'u (`YouTubeGlassNavigationBar.CORNER_RADIUS_FRACTION`, ayar önizlemesi dahil, sekme göstergesi köşeye uyuyor).
  Test APK başlatıldı. Hâlâ taşarsa debug logdaki "Miniplayer progress bar" satırı gerekli.
- **Üçüncü deneme:** %30 köşe onaylandı. Log: "Miniplayer progress bar not found"; çizgi oynatıcının seekbar'ı
  (`SeekbarOnDrawFingerprint`, SponsorBlock `setSeekbarRectangle` mini oynatıcıda right≈1180), ayrı ince görünüm değil.
  Commit `cf3db6127`: görünüm araması kaldırıldı, seekbar `onDraw` başına `MinimalMiniplayerPatch.clipSeekbar` kancası,
  bar modunda kanvas camın düz alt kenarına (köşe yarıçapı kadar içeri) kırpılıyor. Yeni ayar
  `morphe_navigation_bar_glass_round` ("Round glass navigation bar", varsayılan kapalı: %30, açık: %50).
- **Kullanıcı tercihi:** test APK'yı başlatınca bitişini kullanıcı kendisi kontrol eder (bekleme gerekmez, ~4 dk).

### 2026-11-13: Küçük resimde izlenme ve beğeni tek satırda (RYD)

- **Durum (2026-11-13):** kullanıcı son test APK'yı onayladı ("her şey tamam") ve PR'ı dal `feat/feed-like-count-position`
  ile upstream'e açıyor. Sonraki adım: PR numarasını kaydetmek, bakımcı incelemesini takip etmek (dalda çalışmadan önce
  `origin`'den çek, force-push yok).

- **İstek:** Akış küçük resminde sol alttaki izlenme rozetinin (yerinde kalıyor) yanına yatay olarak:
  `[▶][izlenme] | [👍][beğeni] [dikey beğeni/beğenmeme çubuğu][%N]`.
- **Commit `d9091903f`** (dal `claude/morphe-thumbnail-badges-wyg0ny`, upstream `dev` `0306f45b1` üzerinde): yeni ayar
  `morphe_ryd_feed_next_to_view_count` (varsayılan açık, RYD ekranında). `FeedEngagementCountsPatch.placeRow` rozeti
  izlenme rozetinin hemen yanına aynı yükseklik ve yazı boyutunda koyuyor; izlenme rozeti o kenarda köşesiz çiziliyor
  (`FeedViewCountPatch.setBadgeJoined`), araya ince ayırıcı. İzlenme rozeti yoksa satır onun yerinde tek başına.
  Süre rozetine çarpacaksa (dar küçük resim) eski sol üst düzene dönüyor. Shorts'ta başlık çizilene kadar gizli.
- **Testler:** derleme kontrolü run 43359247676 yeşil. Eklerle test APK #100 kırmızı: `quick-download-quality-menu.patch`
  upstream `dev` ucuna (ve `v2.3.0-dev.2`'ye) uymuyor; mod bir sonraki sürüme geçerken yeniden üretilmeli. `v2.3.0-dev.1`
  üzerine taşınmış test dalı `test/thumbnail-badges-row` ile #101. Karar sonrası youtube-morphe'ye `official_only`
  girdisi eklendi (PR 27, birleşti) ve asıl dal yalnızca resmi yamalarla derlendi: **Release YT Morphe #102** (run 43361086444) yeşil, artifact
  `test-build`. Kullanıcı denedi: çalışıyor (ilk açılışta yükleme ara sıra gidip geldi, yeniden açılışta yok).
- **Düzeltmeler (`691547cf7`, `c6b34e46a`):** ayırıcının iki yanında eşit boşluk (izlenme rozeti iç boşluğu ve ikon kenar
  boşluğu hesaba katılıyor); satır sığmazsa izlenme rozetinin üstünde ayrı satır, sonra yazı %90/%80 (kanal Shorts
  ızgarası); ayar listeye döndü `morphe_ryd_feed_counts_position`: Next to view count (varsayılan), Middle right
  vertical (sağ kenar ortası, "Daha sonra izle" altında), Top left vertical (upstream'deki eski düzen);
  `FeedViewCountPatch.EXTRA_MARGIN_DP` 2→0 (süre rozetiyle simetrik). Test APK #104 (run 43368757234) yeşil,
  kullanıcı onayladı ("tam istediğim gibi"). Ayar sağ orta idi (sol yazılmıştı), düzeltildi.
- **Küçük kapaklar (`f789f1546`):** oynatma listesi / kanal Videolar satırlarında süreyi kapak host'u çiziyor, yeri
  bulunamıyordu; `FeedViewCountPatch.estimateDurationBadge` metinden ve yazı ölçeğinden tahmin ediyor (Litho:
  `findThumbnailFrame`, Litho dışı: `updateCompactVideo`). Satır sığmazsa %90/%80, sonra sürenin üstünde. Sağ ortada
  küçük kapakta "Daha sonra izle" boşluğu yok. Test APK #105 (run 43376623130) yeşil, cihazda deneme bekleniyor.
  Kullanıcı onayladı.
- **Son düzeltmeler ve PR dalı (2026-11-13):** en küçük kapaklarda (ekranın kısa kenarının %40'ından dar, ör. oynatma
  listesi satırları) yüzde gösterilmiyor, kanal Videolar sekmesinde gösteriliyor; oynatma listesi satırında kartın
  solundaki süre rozeti (`isThumbnailBadge`'den geçmeyen, `CardInfo.rowBadge`) tanınıyor. Tek commit, upstream `dev`
  `06078d2bc` üzerinde: dal **`feat/feed-like-count-position`** (`300917f88`). Oturum dalı
  `claude/morphe-thumbnail-badges-wyg0ny` eski çalışma geçmişi. Sade açıklamalı karşılaştırma bağlantısı verildi;
  son test APK ile denendikten sonra PR'ı kullanıcı açacak.
- **Derleme düzeltmesi:** değişken adı çakışması (`thumbnailWidth`), ayrı commit `6e4742678` (force-push izni
  verilmedi; dalda 2 commit). Test APK #107 (run 43408786473) yeşil. Derleme kontrolü run 43408791109 ilk denemede
  `QueueRuntimeBoundaryTest` (kuyruk yaması, bizimle ilgisiz) NPE ile düştü, yeniden çalıştırmada yeşil: test ara sıra düşüyor.

### 2026-11-07: Hızlı indir menüsünde kaliteler ve dosya boyutları (YTindir)

- **İstek:** YouTube'daki "Hızlı indir" menüsü (Video 1080p / Ses 192 kbps / Tüm seçenekler) cihaza kaydet
  dalındaki seçim ekranı gibi olsun, tek ekrana sığsın: 2160p 4K ve 1440p 2K (AV1, yoksa VP9), 1080p FHD ve
  720p HD (H.264), yalnızca ses (Opus, M4A, MP3), küçük resim; boyutlar gelsin. 480p yok.
- **Commit `cbfbb45f`** (dal `feat/quick-download-qualities`, upstream `dev` `cd29774f` üzerinde): yalnızca kaliteyi
  uygulayan indiricide (YTindir) yeni menü (`ExternalDownloadButton.showQualityMenu`), boyutlar
  `QuickDownloadFormats` ile `StreamingDataRequest.fetchRequestForDownload`'dan (proto `Format`'a width/height/fps/
  qualityLabel eklendi, `InAppDownloadsPatch.DOWNLOAD_CLIENTS` public). Videoda olmayan kaliteler gizleniyor.
  Intent ekleri: `VIDEO_QUALITY` + `VIDEO_CODEC` (h264/av1), `AUDIO_FORMAT` (opus/m4a/mp3), `TYPE=thumbnail`.
  Derleme kontrolü run 42343221245 başarılı. Yeni metinler yalnızca İngilizce (Crowdin).
- **YTindir tarafı:** `RAMiK4/ytindir` dalı `claude/quick-download-quality-options-hkyzig` (build 68) bu ekleri anlıyor;
  eski YTindir `TYPE=thumbnail`'i video olarak indirir.
- **Son hâl (dal `feat/quick-download-qualities`, 4 commit, son `f8a8d505`):** başlıkta küçük resim, süre, başlık,
  kanal; panel `ThemeUtils.getDialogBackgroundColor()`; 2160p 4K "Best quality", 1440p 2K "Better quality" (AV1/VP9),
  1080p FHD "Recommended", 720p HD "Smaller file" (H.264), fps ve gerçek codec akış okununca; M4A (kbps etiketi,
  "AAC · Source audio"), MP3 (192 kbps, "Opus → MP3 · Recommended"), küçük resim (JPG, "Original size"). Opus yok.
  Gerçek değerler "≈" olmadan, yalnızca okunamayan tahminler "≈" ile. Küçük resim boyutu HEAD ile.
  Son derleme kontrolü run 42355469761, test APK youtube-morphe run 42355471521. Kullanıcı: "çok iyi olmuş".
- **YTindir tarafı:** dal `claude/quick-download-quality-options-hkyzig` (build 70, `860a0c4`); YouTube küçük resmi
  `YoutubeThumbnail` ile doğrudan maxresdefault JPG. Aynı etiketler YTindir'in kalite listesinde de var.
- **YTDLnis:** bu menüyü görmez (`supportsQuickDownloadQuality` yalnızca YTindir), eski Video/Audio/All options menüsü kalır.
- **Karar (2026-11-07):** YouTube tarafı şimdilik tamam. PR açılmayacak: önce YTindir düzeltmeleri yapılıp yeni YTindir
  sürümü yayınlanacak, sonra 4 commit tek commit'e sıkıştırılıp karşılaştırma bağlantısı verilecek (kullanıcı onayıyla).
- **YTindir 2.15.0 yayınlandı (2026-11-07, build 78):** hızlı liste, ekler (`ShareActivity.queueInBackground`),
  geniş videolarda kalite etiketten okunuyor (3840x1920 = 2160p, bu menüdeki `qualityOf` ile aynı mantık).
- **PR hazır (2026-11-07):** commit'ler upstream `dev` `d2383876` üzerine çakışmasız taşınıp tek commit'e sıkıştırıldı:
  yeni dal `feat/quick-download-quality-menu` (`b0bab50b`). Eski dal `feat/quick-download-qualities`'e force-push
  izni verilmediği için o dal olduğu gibi duruyor (artık gereksiz, silinebilir). Derleme kontrolü run 42405289646.
  Upstream PR şablonuna göre başlık ve açıklamalı karşılaştırma bağlantısı kullanıcıya verildi; PR'ı kullanıcı açacak.
- **Tekrar kontrol (2026-11-07):** dal hâlâ upstream `dev` ucunda (`d2383876`), PR henüz açılmamıştı; bağlantı yeniden verildi.
- **Son test (2026-11-07):** youtube-morphe run 42412970551 (PR dalı, `v2.2.0-dev.1` tabanı) cihazda sorunsuz. Son bağlantı verildi:
  YTindir bağlantısız metin, deneysel sürüm kutusu işaretli, "Tested on YouTube 21.44.528 (patches based on v2.2.0-dev.1)".
- **PR açıldı (2026-11-08): #4539.** Bakımcı (LisoUseInAIKyrios) dala "refactor: Simplify the quick download quality
  menu" (`ee1870f3`) commit'ini ekledi ve bizim commit'i küçük bir düzeltmeyle yeniden yazdı (`6587b7a1`).
  Upstream `dev`'deki büyük temizlik commit'i (`2705d3a8`, `getVideoUrl`/`isOpenInPlayer` satır içine alındı)
  `ExternalDownloadButton.java`'da çakıştı: upstream `dev` dala merge edildi (`06e20ff8`, force-push yok), URL satır
  içinde ve `quickExtras` parametresi korunarak çözüldü. Derleme kontrolü run 42456074478 yeşil. Bundan sonra dalda iş
  yapmadan önce `origin`'den çekilecek.
- **Moda eklendi (2026-11-09):** PR birleşmeyi beklerken özellik `RAMiK4/yt-morphe`'ye
  `addons/morphe/quick-download-quality-menu.patch` olarak girdi (PR dalının upstream'e göre farkı; iş akışı resmi kaynağa
  uygular, Morphe içerince atlar, uymazsa derleme durur; TR/RU metinleri `extras/strings`). Sürüm
  `v21.44.528-p2.2.0-dev.2-b95` yayınlandı. Bakımcı dalı değiştirirse yama dosyası yeniden üretilmeli.

### 2026-11-07: YouTube Music cam navigasyon çubuğu (PR 4542 açık)

- Hızlı indir menüsü PR'ı açıldı: upstream PR 4539.
- Eski dal `feat/music-glass-navigation-bar` (`d1dc820b`, ~50 commit geride) force-push yapılmadan yeni dala taşındı:
  **`feat/music-glass-nav-bar`** (`46528ef2`, upstream `dev` `0b7ea38d` üzerinde).
- Çakışma: commit YouTube cam kodunu `shared-youtube`'a (`GlassCapsuleDrawable`, `GlassNavigationBarLayout`,
  `GlassNavigationBarSizePreference`) taşıyor; upstream'deki 0xrxL düzeltmeleri ortak koda işlendi:
  tablette en küçük tuş genişliği (`Buttons.minWidth`, `lastMinButtonWidth`, `getButtonsLayout(appMinWidth)`) ve
  YouTube `CapsuleHost.getCapsule`'da slim status bar. Upstream "blur yalnızca Android 14+" (YouTube) korunuyor.
- Açık karar: Music kendi bulanıklığını Android 12+ RenderEffect (öncesi yazılım) ile çiziyor; YouTube'daki 12/13
  kısıtlaması Music'e uygulanacak mı kullanıcıya soruldu.
- Testler: derleme run 42417396280, YT Music test APK `yt-music-morphe` run 42417411050, YouTube test APK
  `youtube-morphe` run 42417417732 (hepsi başarılı); cihazda deneme bekleniyor, sonra PR bağlantısı.
- Kullanıcı ikisini de denedi, ciddi sorun yok. Bulanıklık kararı: Music'te Android 12+ açık kalıyor, sorun olursa
  karar bakımcılara (PR açıklamasında belirtildi). YT Music 9.45.51 kaynağıyla yeni test APK run 42419605285.
  YouTube debug logunda hata yok (tek toast "You have the latest version", ayarlarda güncelleme denetimi).
  PR karşılaştırma bağlantısı verildi.
- **PR açıldı (2026-11-07): upstream PR 4542**, bakımcı incelemesi bekleniyor.

### 2026-11-07: Glass navigation bar durumu ve YouTube Music cam çubuğu

- Upstream `dev`'de YouTube cam çubuğu PR'larımız (4338, 4426, 4447, 4452) ve 0xrxL'nin sonraki düzeltmeleri var
  (tablette uç tuşlar, gizli mod/bağlantı çubuğu, Android 11 siyah bant, boyut önizlemesi).
- YouTube'da varsayılan opaklık upstream'de **50**. %20 varsayılan yalnızca dal `feat/music-glass-navigation-bar`
  (`d1dc820b`, YouTube Music cam çubuğu, upstream'de PR yok) içinde ve yalnızca Music ayarı için; YouTube için %20
  yapan bir commit hiçbir dalda bulunamadı.

## 2026-11-07 tarihinde taşınan kayıtlar

### 2026-11-05: Glass navigation bar: 3 tuşlu gezinmede uzama (YouTube 21.30.216)

- **Bildirim (issue 4443):** dev.11, YouTube 21.30.216, 3 tuşlu gezinmede kapsül yine uzuyor (PR 4426'dan sonra).
- **Log:** base 119, app room 0, applied height 338, bottom padding 110. 338 = 119 + 110 + 109: YouTube odayı
  yüksekliğe 109 (padding'den 1 px az, yuvarlama) olarak eklemiş, PR 4426'daki tam eşitlik koşulu tutmamış.
- **Düzeltme `d2544c9d`** (dal `fix/glass-room-rounding`, upstream `dev` `6d241067` üzerinde): görülen oda padding'den
  en çok 2dp farklı olabilir, görülen değer (yükseklik − taban) saklanıyor. Derleme kontrolü run 42052452844,
  test APK (21.44.528) youtube-morphe run 42052458673. Doğrulama 21.30.216 kullanan bildiren kullanıcıda (.mpp ile).
- **İkinci kullanıcı (aynı issue, 20.10.38 userAgent):** gesture ↔ 3 tuş geçince kısa/uzun kapsül, yeniden başlatınca
  düzeliyor. Log: yeni çubukta taban eski çubuğun statik `appRoom`'uyla hesaplanmış (144 − 48 = 96, 144 − 142 = 2).
  Düzeltme `99f18f24` (aynı dal): taban çubuğun kendi oda alanıyla (`patch_getSystemButtonsRoom` köprüsü), `appRoom`
  padding'le sınırlı. Derleme kontrolü run 42061931475, test APK youtube-morphe run 42061939453. Tek .mpp ile iki
  kullanıcı da deneyecek. Shorts açık tema PR'ı: 4447.
- **Doğrulandı + PR hazır (2026-11-05):** İki kullanıcı da düzeldiğini bildirdi. İki commit upstream `dev` `0223075c`
  (Shorts PR 4447 birleşmiş) üzerinde tek commit `84f9ba4d`, `fix/glass-room-rounding` force-push. Karşılaştırma
  bağlantısı verildi, PR'ı kullanıcı açacak. Not: `git reset --soft upstream/dev` yalnızca dal upstream ucunun üstündeyken.
- **Birleştirildi:** PR 4452 (`6d6c523e`, issue 4443 kapanır) ve Shorts açık tema PR 4447 (`0223075c`) upstream `dev`'de.
  Test dalları (`test/glass-room-field`, `test/glass-shorts-light`) artık gerekmiyor.

### 2026-11-05: Glass navigation bar: açık temada Shorts'ta beyaz panel

- **Bildirim (bir kullanıcı, 2.1.0-dev.11, YouTube 21.44.528):** açık temada Shorts'ta alt panel beyaz görünüyor.
- **Tahmin (doğrulanmadı):** Shorts oynatıcısı çubuğun üstünde bitiyor; cam kapsül dışını saydam bıraktığı için
  arkadaki pencere arka planı (açık temada beyaz) görünüyor. Koyu temada aynı alan koyu olduğu için fark edilmiyor.
- **Düzeltme `1a85a39e`** (dal `test/glass-shorts-light`, etiket `v2.1.0-dev.11` üzerinde; cam kodu o tarihten beri
  upstream'de değişmedi): Shorts stilinde kapsülün etrafı siyah çiziliyor. Test: youtube-morphe run 42038915670,
  derleme kontrolü run 42038920804.
- **Doğrulandı (2026-11-05):** Kullanıcı: tahmin doğru, test APK'sında düzeldi. PR dalı `fix/glass-shorts-light-theme`,
  upstream `dev` `d0b98475` üzerinde tek commit `e32ff66f`. Karşılaştırma bağlantısı verildi, PR'ı kullanıcı açacak.
  Not: upstream `dev` force-push ile yeniden yazılmış; fetch'te `+dev:refs/remotes/upstream/dev` kullan.

### 2026-11-02: Navigation bar: cam (glass) stili (PR 4338 açık)

- **PR:** https://github.com/MorpheApp/morphe-patches/pull/4338 (kullanıcı açtı, 4 ekran görüntüsü tabloda).
- **Bakımcı değişiklikleri (dalımıza push):** `b364857f` (Liso): renk tonu yansıma yerine YouTube'un Paint'i oluşturduğu
  yerde kancayla düşürülüyor (`GlassNavigationBar.lightenBlurTint`, Fingerprints.kt'de yeni parmak izi), köprüler hep
  ekleniyor, `PIVOT_BAR` NavigationBarPatch'ten, boyutlar sabit. `e164fc8a` (0xrxL): yalnızca `dev` birleştirmesi.
  Bu dalda artık yerel commit atmadan önce `origin/ccr-039f9d55-3ljch4` çekilmeli (force-push yapılmamalı).
- **Açık istek (0xrxL, ekran kaydıyla):** "Increase the reposition offset, otherwise the animation end will not hide the
  navigation bar." Video bu ortamdan açılamıyor (upstream web/API proxy'de kapalı). YouTube kodu: `Lrxc.p(ZZ)` gizleme
  ya translationY (gösterirken başlangıç `lp.height`=168, gizlerken hedef `getHeight()`=203) ya da LayoutParams yüksekliği
  animasyonu; `Lrxc.X(FZ)` kaydırmaya bağlı `translationY = f * getHeight()`. Kök neden henüz belli değil, kullanıcıdan
  videonun tarifi/indirilmesi istendi.
- **Reposition sonucu (2026-11-03):** Kullanıcı açıkladı: 0xrxL minimal / minimal 2 mini oynatıcı + "Yukarı kaydırarak
  genişlet" kullanıyor; mini oynatıcıyı yukarı sınıra sürükleyip tutarken altta kapsülün üst kısmı (~35px, eklediğimiz oda)
  görünüyor, parmak kalkınca çubuk tamamen gizleniyor. YouTube o sürüklemede çubuğu eski yüksekliğe (168) göre kaydırıyor
  olmalı. Kod değiştirilmedi (kullanıcı kararı: mevcut hâl iyi, az veriyle çalışan yöntemi bozma); 0xrxL'e açıklama yanıtı
  yazıldı, istenirse ofseti ölçekleme sonraki adım. Açık soru (bir kullanıcı): Şeffaf/Yarı saydam yoğunluğu için kaydırıcı.
- **Opaklık kaydırıcısı (test, PR'a eklenmedi):** Dal `test/glass-opacity` (= PR dalı `e164fc8a` + `33cec069`). Ayar
  `morphe_navigation_bar_glass_opacity` (SeekBarPreference 0-100, varsayılan 50, cam ayarına bağlı). Ölçek = değer/50:
  Yarı saydam bulanıklık tonu koyu %30, açık %40 (50'de), Şeffaf dolgu her iki temada %50, Shorts %45; 0 = hiç ton/dolgu
  (yalnızca kenar, parlaklık, gölge), 100 = iki katı (en çok %100). Test: youtube-morphe run 41579198443, derleme
  kontrolü run 41579195193. PR'a mı ayrı PR'a mı eklenecek: kullanıcı karar verecek.
- **Kaydırıcı test 1 (run 41579198443):** Ayarlar çalışıyor, logda hata yok (ton 206 -> 77). Kullanıcı: Yarı saydam
  varsayılanı koyu %40, açık %50 olsun. Düzeltme `62360920` (test dalı), test APK youtube-morphe run 41582123102.
  Öneri: PR 4338'e ayrı commit olarak eklemek (varsayılan ton değişikliği zaten PR'a girmeli); karar kullanıcıda.
- **Kaydırıcı PR'a eklendi (2026-11-03):** Kullanıcı onayladı. PR dalına (bakımcı commit'lerinin üstüne, force-push yok)
  tek commit `df80d60a` "feat(YouTube - Navigation bar): Add `Glass opacity` slider" (kod `test/glass-opacity` ile aynı).
  Derleme kontrolü run 41583382711 başarılı. Soruyu soran kullanıcıya PR yorumu metni verildi.
- **0xrxL düzeltmesi `88ba5382` (2026-11-03):** Reposition sorununu kendisi çözdü: `PivotBar.setTranslationY(F)` override'ı
  (addBridge) → `GlassNavigationBar.getTranslationY`: YouTube çubuğu verdiği yükseklik kadar kaydırınca (sürükleme
  translation'ı, kaydırmada negatif alt margin) eklenen oda da aynı oranda ekleniyor; ortak `getAddedRoom`. Mantıklı,
  bizim yöntemle uyumlu. Test APK: youtube-morphe run 41596409164. Üstteki Home/Subs sekme çubuğundaki hap biçimli
  seçim göstergesi bizden değil (yalnızca `pivot_bar`'a dokunuyoruz), YouTube'un tasarımı/denemesi.
- **Uzamış kapsül hatası (2026-11-04):** Bazı kullanıcılar (3 tuşlu/jest, çubuk sistem tuşlarının üstünde) yeniden
  başlatınca kapsülün ~1,7 kat uzadığını, ikonların ortada kaldığını bildirdi. Tahmin: YouTube'un yüksekliğe zaten
  eklediği sistem odası (statik `appRoom`, kancalardan öğreniliyordu) yanlış/eski kalınca oda iki kez ekleniyor.
  **Log (2026-11-05, etkilenen kullanıcı):** "Disable layout updates" açıkken oluyor (kullanıcı tespiti). Log: base 156,
  app room 0, sonra çubuk 430 = 156 + 137 + 137 (sistem odası 137 iki kez). YouTube odayı yüksekliğe bizim kancamızdan
  (`getNavigationBarBottomPadding`) geçmeyen bir yolla eklemiş, `appRoom` 0 kalmış. Düzeltme (alanı okumak) bu durumu
  çözmeli. Teşhis logu `66bad27f` ("Glass navigation bar measure, height: .. padding: .. app room: .. added: .."),
  test: youtube-morphe run 41897213414, derleme kontrolü run 41897218687. Beklenen: app room 137, added 0.
  **Log 2 (alan düzeltmesiyle):** sorun sürdü: "measure, height: 293 padding: 137 app room: 0 added: 137" → çubuğun
  alanı da 0, YouTube odayı yüksekliğe başka yoldan ekliyor. Düzeltme `75047423`: ölçümde yükseklik − taban = alt padding
  ise oda "uygulamanın eklediği" olarak hatırlanıyor (padding değişene kadar), app room = max(alan, görülen). Debug:
  "Glass navigation bar room added by the app: 137". Test: youtube-morphe run 41907052069, kontrol run 41907058434.
  Kullanıcının cihazında ayar açıkken de sorun çıkmıyor; test sorunu yaşayan kullanıcıda.
  **Çözüldü (2026-11-05):** Sorunu yaşayan kullanıcı test APK'sıyla onayladı. PR için yalnızca "görülen oda" kısmı
  (alan köprüsü ve teşhis logu yok) upstream `dev` `0295f21b` (cam boyutu ayarı #4424 dahil, `heightDelta` var) üzerine
  tek commit `125ece5a`, dal `fix/glass-navigation-bar-height`, derleme kontrolü run 41920459202. Karşılaştırma
  bağlantısı verildi. **PR:** https://github.com/MorpheApp/morphe-patches/pull/4426 (kullanıcı açtı, açıklama kısaltıldı).
  0xrxL uyarısı: cam boyutu ayarı (#4424) değişikliklerine dikkat. Dalımız zaten #4424 (`0295f21b`) üzerinde; o tarihten
  sonra `GlassNavigationBar.java`'ya upstream commit'i yok, çakışma yok. PR dalı test APK'sı (boyut ayarıyla birlikte):
  youtube-morphe run 41928728346. **PR 4426 birleştirildi** (upstream `dev` `a4913def`). Test eden kullanıcı: cam sorunu düzeldi;
  "tema yaması hariç tutulunca açılışta çökme" sürüyor. Cam kodunda tema yamasına bağımlılık yok (yalnızca
  `ThemeUtils.getAppBackgroundColor`, varsayılanlı, ve `Utils.isDarkModeEnabled`); muhtemelen bizden değil,
  çökme yığın izi (logcat) gerekli. `test/glass-room-field` yalnızca test.
  Kullanıcının cihazında sorun hiç yok (desteklenen deneysel sürüm, 3 tuş dahil); tahmin doğrulanamadı, etkilenen
  kullanıcılardan log ve YouTube sürümü gerekli. Test APK yalnızca gerileme kontrolü için. PR 4338 upstream'e birleştirildi (`6d740979`),
  dev.8'de cam için ek upstream commit'leri var. Düzeltme `a5846fb0` (dal `test/glass-room-field`, etiket
  `v2.1.0-dev.8` üzerinde): oda çubuğun kendi alanından (`patch_getSystemButtonsRoom` köprüsü) okunuyor, `setAppRoom`
  kaldırıldı. Test: youtube-morphe run 41840007305, derleme kontrolü run 41840012334. Doğrulanınca upstream `dev`
  üzerine yeni bir fix PR'ı olarak hazırlanacak (eski PR dalı birleşti, kullanılmaz).
- **Son durum (2026-11-03):** Kullanıcı test etti: çubuk sürüklemede tamamen gizleniyor. 0xrxL dalı yeni `dev` üzerine
  yeniden yazdı (commit hash'leri değişti: `922ad346` ana, `87899ecf` Liso, `da341e22` kaydırıcı, `1987cafa` gizleme) ve
  `d6f04ca6` ekledi: snackbar'lar cam çubuğun eklenen odası kadar yukarı (`GlassNavigationBar.getAddedRoomOnScreen`,
  `NativeSnackbarPatch.removeExtraBottomRoom`). 0xrxL birleştirmek için onay istedi. Son dal test APK: youtube-morphe run
  41602315504. Dal artık yerelde değiştirilmeyecek; gerekirse önce `origin`'den çekilecek.

- **Durum:** İlk sürüm yazıldı, cihazda henüz test edilmedi.
- **Dal:** `ccr-039f9d55-3ljch4`, upstream `dev` `67b7f769` üzerinde, commit `3a9f1494`.
  Derleme kontrolü run 41453276056, test APK youtube-morphe run 41453301121 (`patches_source`, publish kapalı).
- **Ne yapıyor:** Yeni ayar `morphe_navigation_bar_glass` (varsayılan kapalı, "Navigation bar" ekranında, stil listesinin
  altında). `GlassNavigationBar.java`: `pivot_bar`'ın arka planı tek bir özel Drawable (gölge, yarı saydam dolgu,
  üstten alta parlaklık, geçişli 1dp kenar, seçili sekme kapsülü 200ms kayarak). Kapsül yatay 12dp, üst 6dp, alt 8dp +
  `pivot_bar` alt padding'i (sistem butonları/jest alanı). Düzen ve yükseklik değişmiyor, yatay padding verilmedi
  (gösterge kapsül içine kırpılıyor, en fazla 96dp). Arka plan PreDraw ile korunuyor; Shorts'ta her zaman koyu cam;
  çubuk yatay alt bar değilse (genişlik ≤ 2×yükseklik) YouTube'un arka planı geri veriliyor. Cam açıkken YouTube'un
  bulanıklığı (`useNavigationBarBlur`) kapalı.
- **Upstream değişikliği:** `DISABLE_TRANSLUCENT_NAVIGATION` artık yok (deprecated → `NAVIGATION_BAR_STYLE` enum:
  Default/Translucent/Transparent/Opaque). Ayar Opaque stilde kullanılamıyor (`GlassAvailability`), ikisi açıksa opak kazanıyor.
- **Test 1 (run 41453301121):** Kapsül dışı saydam (YouTube'un çubuk arka planı `pivot_bar` arka plan drawable'ıymış),
  ama kapsül dar: ikonlar üstten, etiketler alttan ve kenarlardan taşıyor; bulanıklık yok. Düzeltme `1e985afe`: kapsül
  butonların tüm yüksekliği (üst 0, alt buton alanı + en çok 4dp), yatay 10dp; `pivot_bar`'a yatay padding 20dp (PreDraw
  ile korunuyor, ray düzeninde geri veriliyor); YouTube'un arka planı (renk/opak değilse) kapsüle kırpılıp altta çiziliyor,
  `useNavigationBarBlur` artık camı kapatmıyor → Yarı saydam stilde (Android 12+) gerçek bulanıklık. Dolgu bunun üstünde 1/3.
  Hata olursa ("app background failure") YouTube arka planı bırakılıyor. Test: youtube-morphe run 41458468427,
  derleme kontrolü run 41458461269.
- **Test 2 (run 41458468427):** Butonlar kapsülün içinde; Yarı saydam ve Varsayılan stilde gerçek bulanıklık var, Şeffafta
  bulanıklıksız. Yatay ekran ve sekme göstergesi çalışıyor. Logda hata yok ("Glass navigation bar applied", sekme
  değişimleri). Kapsül karanlık temada oldukça koyu (YouTube'un kendi tonu + bizim 1/3 dolgu); daha saydam olsun mu
  kullanıcıya soruldu. Aydınlık tema, mini oynatıcı, kaydırınca gizlenme, 3 tuşlu gezinme henüz test edilmedi.
- **Test 3 (aydınlık, 3 tuş, Shorts):** Hata yok, yalnızca tasarım. Kullanıcı: daha saydam, dolgu kaldırılsın (liquid
  glass'a en yakın). Düzeltme `b5849e58`: bulanık YouTube arka planı üstünde dolgu yok (Şeffaf stilde dolgu kalıyor),
  karanlıkta parlaklık/kenar biraz güçlü. Soru: kapsül alta yapışık görünüyor, havada durabilir mi? Düzen değişmeden
  yukarı taşınamaz (butonlar çubuğun tüm yüksekliğini dolduruyor; daha yukarısı çubuğu uzatmak = akış alt boşluğu/mini
  oynatıcı riski). Teşhis için "Glass navigation bar applied" satırına yükseklik/alt padding/alt boşluk eklendi.
  Test: youtube-morphe run 41464087817, derleme kontrolü run 41464082281.
- **Test 4 (run 41464087817):** Log: `pivot_bar` yükseklik 168, alt padding 0, altında boşluk 0 (kullanıcının cihazında
  sistem alanı yok, kapsül ekranın en altına değiyor); YouTube arka planı sınıfı `auyq` (frosted). Kullanıcı: bulanıklık
  fazla koyu, ~%30 olsun; havada durması sorun çıkarmazsa iyi olur. Düzeltme `ed2f3854`: (1) `getNavigationBarBottomPadding`
  ve slim status bar yolunda alt oda en az 10dp (`GlassNavigationBar.getFloatingRoom`; YouTube'un sistem butonları
  odası gibi yüksekliğe ekleniyor, akış bunu izliyor); kapsül bu 10dp'nin üstünde biter. (2) `auyq` alanları yansıma ile
  taranıyor: yarı saydam Paint/ColorDrawable rengi karanlıkta %35, aydınlıkta %55'e düşürülüyor; aynı değerli int alanlar
  da. Debug: "Glass navigation bar floating room:", "Glass app background paint/color/int:". Test: youtube-morphe run
  41469305013, derleme kontrolü run 41469298297. Riskler: mini oynatıcı/akış alt boşluğu 10dp kayabilir.
- **Test 5 (run 41469305013):** Bulanıklık tonu çalıştı (log: `auyq.h` Paint `ce0f0f0f` → `590f0f0f`), kullanıcı beğendi.
  Kapsül havada değil: sistem alanı yokken YouTube alt padding'i hiç ayarlamıyor, `getNavigationBarBottomPadding` çağrılmıyor.
  Düzeltme `c7c58c27`: PreDraw'da alt padding < 10dp ise `PivotBarAccess.patch_setSystemButtonsRoom(10dp)` + setPadding
  (post ile, slim status bar yöntemi gibi). Debug: "Glass navigation bar floating room set:". Test: youtube-morphe
  run 41484339276, derleme kontrolü run 41484333884.
- **Test 6 (run 41484339276):** Kapsül havada, görünüm iyi. Sorunlar: kaydırınca gizlenip gelirken titreme, hızlı
  kaydırmada çubuk parçalanıyor/üst üste biniyor, sekme değişince 1-2px inip çıkıyor. Log: "floating room set: 0 -> 35"
  94 kez (bir şey alt padding'i sık sık 0'a çekiyor, biz post ile geri koyuyorduk → arada hatalı kare). YouTube APK
  (youtube-morphe draft release "source", 21.44.528) androguard ile incelendi: `PivotBar` bir `HorizontalScrollView`
  (`avni`); oda alanı `s`, yükseklik `i()` = `t + s`; padding'i yalnızca `Lrxc.L` (insets) ve `Lrwx.accept` yazıyor
  (ikisi de bizim kancalı yolumuz, ama "floating room:" logu yok → çağrılmıyor; bayrak 45649805 açıkken `L` atlanıyor).
  Sıfırlayan kaynak bulunamadı. Düzeltme `6603c08b`: padding/oda PreDraw içinde aynı karede geri konuyor ve o kare
  atlanıyor (en çok 2 ardışık kare); kapsül yan boşluğu 12dp. Test: youtube-morphe run 41501442214, kontrol run 41501437245.
- **Test 7 (run 41501442214):** Titreme, sekme geçişinde inip çıkma düzeldi. Kalan: otomatik gizleme açıkken çubuk
  gelip giderken düşük fps hissi (sıfırlamada kare atlıyorduk). Düzeltme `6f9529d3`: Kotlin'de `PivotBar`'a
  `setPadding`/`setPaddingRelative(IIII)` override'ı (addBridge, invoke-super üst sınıf `avni`), alt değer
  `NavigationBarPatch.getNavigationBarPadding` → `GlassNavigationBar.getFloatingRoom`; padding artık sıfırlanmıyor,
  PreDraw yolu yalnızca yedek. Test: youtube-morphe run 41506122855, kontrol run 41506118141.
- **Test 8 (run 41506122855):** Akıcı oldu, ama butonlar üstten/yanlardan taşıyor. Log: "height: 168 bottom padding: 35":
  override padding'i en baştan 35 yaptığı için yüksekliği artıran `patch_setSystemButtonsRoom` hiç çağrılmadı. Düzeltme
  `bfc10b0a`: PreDraw'da padding ≤ 10dp iken LayoutParams yüksekliği son ayarladığımızdan farklıysa oda yeniden veriliyor
  (döngü yok: sonuç aynıysa tekrar çağrılmaz). Debug: "Glass navigation bar height: a -> b". Test: youtube-morphe run
  41509136605, kontrol run 41509130682.
- **Test 9 (run 41509136605):** Butonlar kapsülün içinde. Ama log: "bar height: X -> 203" 699 kez, X 168'den 1'e kadar →
  YouTube otomatik gizlemede çubuğun LayoutParams yüksekliğini 168→0 canlandırıyor, biz her karede 203'e çekiyorduk.
  Düzeltme `f091cef6`: yükseklik PreDraw'da değil, `PivotBar.onMeasure(II)` override'ında (addBridge, PROTECTED) ekleniyor:
  EXACTLY yükseklik h için ek = alt padding − YouTube'un kendi odası (`appRoom`, `getNavigationBarBottomPadding` yolundan);
  h < taban ise orantılı (animasyon bozulmuyor). Taban = apply anında LayoutParams yüksekliği − appRoom. Debug:
  "Glass navigation bar base height:". Test: youtube-morphe run 41512912017, kontrol run 41512905810. Kullanıcı PR istedi,
  bu testten sonra tek commit'e sıkıştırılıp karşılaştırma bağlantısı verilecek.
- **Test 10 + PR (2026-11-03, run 41512912017):** Kullanıcı onayladı ("her şey tamam, daha stabil"). Log temiz: taban 168,
  çubuk 203, "height: X -> 203" yok. Upstream `dev` `f3a64b6c` üzerinde tek commit `b1eb28ec`, `ccr-039f9d55-3ljch4`
  force-push, derleme kontrolü run 41516593339 başarılı. Karşılaştırma bağlantısı verildi, PR'ı kullanıcı açacak.
  Eski ara commit'ler yerel `backup/glass-before-squash` dalında.
- **Belirsizlikler:** YouTube'un bulanık arka planı `pivot_bar`'ın arka planı mı yoksa ayrı bir view mı (kapsül dışı
  saydam görünmezse buna bakılacak); Default stilde hesap saydam düzende değilse kapsül dışında içerik değil uygulama
  arka planı görünür (Translucent/Transparent önerilir).

### 2026-11-02: Copy text: açıklama ve gönderilerde metin seçme (PR 4317 açık)

- **PR:** https://github.com/MorpheApp/morphe-patches/pull/4317 (kullanıcı açtı, 4 ekran görüntüsü Additional context'te).

- **İstek:** Gönderilerde ve video açıklamalarında istenen kelime/cümleyi seçip kopyalama. Upstream "Copy text"
  yalnızca başlığı ve yorumları bütün olarak kopyalıyordu (uzun basma).
- **Değişiklik `11153c5c`** (dal `ccr-88e9ea31-1yc38m`, upstream `dev` `86cd3501` üzerinde): yeni ayar
  `morphe_copy_select_text` (varsayılan açık, General). Açıklama (`description_rich_text_list`, Shorts
  `cell_description_body`) ve gönderi (identifier'da "post", yorumlar hariç, ≥8 karakter) metinleri
  `hookLithoSpannableString` ile kaydediliyor; uzun basınca seçilebilir metinli pencere (CustomDialog,
  `setTextIsSelectable`) + "Copy all". Karşılaştırma boşluklar normalize edilerek, kesik metin başlangıçla.
  Tıklanabilir üst yoksa (açıklama) uzun basma metni çizen host'a konuyor.
- **Test 1 (run 41396885932):** Kullanıcı onayladı (akış, kanal Gönderiler, açıklama; seçim ve kopyalama çalışıyor).
  Sorun: bağlantılar gönderide göründüğü gibi kısaltılmış ("site.com/ab...") geliyordu. Düzeltme `a0ee3f1d`:
  `hookElement` ile post/açıklama elementlerindeki bağlantılar (YouTube `/redirect?q=` ise hedef) saklanıyor; pencerede
  "..."/"…" ile biten kelime, şemasız başlangıcı eşleşen tam bağlantıyla değiştiriliyor (Copy all dahil).
  Test: youtube-morphe run 41399215805, derleme kontrolü run 41399212631.
- **Test 2 (run 41399215805):** Bağlantılar hâlâ kısaltılmış (patreon "pos...", youtu.be "?si=xEpzH..."); element
  verisinden bulunamadı. Düzeltme `b20caf88`: metnin link span'larında (ClickableSpan/özel span, URLSpan) yansıma ile
  (BFS, derinlik 6, 400 nesne) URL/`/redirect?q=` aranıyor, gösterilen metin → bağlantı saklanıyor. Debug log:
  "Select text element links:", "Select text link:", "Select text link not found:", "Select text shortened link not found:".
  Test: youtube-morphe run 41404217677, derleme kontrolü run 41404214358.
- **Test 3 + PR (2026-11-02):** Span yöntemi de çalışmadı; kullanıcı kararı: bağlantılar YouTube'da göründüğü gibi
  kalsın, bağlantı kodları çıkarılsın. İlk sürüm upstream `dev` `b031d640` (v2.1.0-dev.6) üzerinde tek commit `2cbdb39e`,
  `ccr-88e9ea31-1yc38m` force-push, derleme kontrolü run 41413681481 başarılı. Karşılaştırma bağlantısı verildi,
  PR'ı kullanıcı açacak.

### 2026-11-01: Patches update notice: dev sürümleri ayarı (PR 4178 açık)

- **PR:** https://github.com/MorpheApp/morphe-patches/pull/4178 (dal `feat/patch-update-notification`, ilk commit `88e9ce6b`).
- **Yorumlar (Stark-0505, prat89, MarcaDian):** dev sürümleri neredeyse her gün çıktığı için bildirim yalnızca kararlı
  sürümlerde olmalı; dev isteyen ayardan seçebilmeli; hiç istemeyen kapatabilmeli (ana ayar zaten varsayılan kapalı).
- **Değişiklik `a2f4b76f`:** "Include dev releases" alt ayarı (`morphe_patches_update_notice_dev_releases`, varsayılan
  kapalı, ana ayara bağlı). Eskiden dev yamalarında dev sürümleri otomatik dahildi (`Utils.isPreReleasePatches`).
  Önbellek ayarı da saklıyor; ayar değişince veya yamalar değişince saatlik bekleme olmadan yeniden kontrol.
- **Test:** `test/patch-update-notice-preview` (1.49.0-dev.10 bildiriyor; v2.0.0 kararlı olduğu için varsayılanla
  bildirim çıkmalı, ayar açılınca 2.1.0-dev.x), youtube-morphe run 41303615067, derleme kontrolü run 41303617047.
- **Test 1 (run 41303615067):** Kullanıcı onayladı: varsayılanla 2.0.0, dev ayarı açıkken 2.1.0-dev.5 gösteriliyor.
  İstekler: iki ayar ayarlar ekranında alt alta olsun; değişiklik listesi youtube-morphe'deki güncelleme penceresi gibi
  görünsün. Düzeltme `000590df`: ayarlar `noTitleUnsortedPreferenceCategory` içinde; bölüm başlıkları kalın, 1.15x ve altında
  ince çizgi (`RuleSpan`), maddeler tam boyutta, alt satırlar "• " genişliğine hizalı. Test: youtube-morphe run 41307447901,
  derleme kontrolü run 41307450058. Onaydan sonra PR'a yorumculara yanıt notu yazılacak.
- **Test 2 (2026-11-01):** Kullanıcı onayladı. PR yorumu (3 ekran görüntülü tablo) metni verildi, kullanıcı ekleyecek.

### 2026-10-29: Return YouTube Dislike akış beğeni rozeti kararlılığı

- **PR durumu:** Çeviri ve Download post images PR'ları bakımcı tarafından birleştirildi; Feed video actions PR'ı açıldı.
- **Kod:** `FeedEngagementCountsPatch.java` (upstream'de; bizim `de420c27`/fork `28efd7a4` yerleşim eklememiz dahil).
- **Gözlem:** Logda ~600 "Duration badge not found ... thumbnail: Rect" (FeedViewCountPatch.findThumbnailFrame); süre
  çoğu kez tüm küçük resmin host'unda çiziliyor. Rozet süre varsa onun üstüne, yoksa küçük resimden tahminle
  konuyor; iki yol arasında gidip gelince zıplıyor. Ayrıca kart yeniden yerleşirken video bir an bulunamazsa
  rozet kaldırılıp yeniden ekleniyor (yanıp sönme).
- **Düzeltme `009d6f8d`** (dal `fix/feed-engagement-counts`, upstream `dev` `82103d36`): video bir an bulunamazsa,
  kart ayrılmadıysa ve yeniden kontrol bekliyorsa (`FeedVideoCardsPatch.isRetryPending`) rozet korunuyor; aynı video
  ve aynı genişlikte süreye göre bulunan yer saklanıp süre bulunamadığında kullanılıyor.
  Test: youtube-morphe run 40943783037, derleme kontrolü run 40943777993.
- **Test 1 (run 40943783037):** Taze açılışta aramada ve gönderi videolarında (KanalD) rozet hızlıca yanıp sönüyordu,
  yeniden açılışta yok. Kare müzik videolarında artık çıkıyor. Başka sayfalarda gezinip ana sayfaya dönünce rozet
  kayboluyor. Sebep (tahmin): `FeedVideoCardsPatch.textVideoIds` (4000 metin, LRU) başka sayfaların metinleriyle
  doluyor, akış öğeleri yeniden ayrıştırılmadan gösterilince kartlar eşleşmiyor. Düzeltme `d7b1da32`: bulunan kartların
  ≥20 karakterlik metinleri ayrı bir haritada (1000, çakışmada AMBIGUOUS) tutuluyor; ana haritada hiç eşleşme yoksa
  bu haritadan en az iki metin aynı videoyu göstermeli. Test: youtube-morphe run 40950420057, kontrol run 40950414491.
- **Test 2 + PR (2026-10-29):** Kullanıcı: yanıp sönme yok, genel olarak daha stabil; çok gezinip dönünce bazı
  rozetler hâlâ kayboluyor, kaydırınca geri geliyor (kabul edildi; "ana sayfa yeniden yüklenmesin" ayarı açık).
  Raflara eklenmeyecek (kullanıcı kararı). Upstream `dev` `ba1ac737` üzerinde tek commit `dd9240f0`,
  `fix/feed-engagement-counts` force-push; karşılaştırma bağlantısı verildi.
- **Tasarım gereği:** Yana kaydırmalı raflarda (Yeniden dinleyin, En alakalı vb.) rozet ve Daha sonra izle yok
  (`hasHorizontalList`). Eklenmesi yeni özellik; kullanıcıya soruldu.
- **Abonelikler yapışma:** Video kartından sonra gelen gönderide boşluk kayboluyor (gezinip dönünce). "Feed card
  layout" (upstream, 0xrxL) kart şablonlarını değiştiriyor; bizim yamalar yalnızca overlay çiziyor. Upstream'e bildirilebilir.

### 2026-10-29: Feed video actions düzeltmeleri

- **Download post images PR'ı:** Kullanıcı upstream'e açtı (2026-10-29). Çeviri PR'ı da açılmıştı.
- **Sorun 1 (düzeltme yazıldı):** Gömülü videolu gönderilerde (Honor, Yandex) Daha sonra izle butonu gönderinin ⋮
  menüsünün üstünde. Sebep: buton hep kök host'un üst sağına konuyordu; gönderide video başlık+metnin altında.
  Düzeltme `cba5fb5d` (dal `fix/feed-video-actions`, upstream `dev` `a3b34d75` üzerinde): küçük resmin üstü süre
  rozetinin altından hesaplanıyor (alt boşluk 8dp, yükseklik genişlik×9/16; üst yarıdaysa 0 = eski davranış); süre
  yoksa (canlı) menü butonu küçük resmin ≤64dp altındaysa 0, değilse buton gösterilmiyor. Süre rozeti mount edilmemişse
  aynı menü butonu için önceki değer kullanılıyor. Test: `test/post-fixes-dev11` + bu commit, youtube-morphe run 40922117770.
  Derleme kontrolü run 40922112366.
- **Test 1 (run 40922117770):** Gönderi menüsüne binme düzeldi. Yeni sorun: kare küçük resimlerde (müzik) buton sağ
  ortadaydı (16:9 varsayımı). Log (İngilizce): `Learned feed menu button pattern: Action menu` ilk menü açılışında;
  öncesinde Türkçe öğrenilmiş kalıp eşleşmediği için hiçbir kartta buton yoktu (Sorun 2'nin kök nedeni).
  Düzeltme `3366aa72`: kalıp dille saklanıyor (`dil|kalıp`, dil = view kaynaklarının ilk locale'i; eski değer/başka dil
  = öğrenilmemiş, şekil + süre rozeti ile çalışır); küçük resim yalnızca üstünde harfli metin varsa (gönderi) aşağıda
  sayılıyor, yoksa üstte (kare de olsa). Test: youtube-morphe run 40931504323, derleme kontrolü run 40931498980.
- **Test 2 + PR (2026-10-29):** Kullanıcı onayladı (her dilde buton hemen görünüyor, kare ve gömülü doğru). Upstream
  `dev` `82103d36` üzerinde tek commit `a647f8ae`, `fix/feed-video-actions` force-push; karşılaştırma bağlantısı verildi.
- **Filtre çipleri:** Kullanıcı buldu: YouTube hesabı yeni üst sekme düzenine (Ana Sayfa/Abonelikler/Müzik/Canlı)
  almış, "Disable toolbar navigation tabs" ayarı açıkken filtreler gizleniyordu; kapatınca düzeldi (upstream ayarı).
- **Upstream kaynaklı olabilecekler:** Ana sayfa filtre çipleri (Tümü/Müzik) kayboldu; Abonelikler'de kartlar
  arası boşluk kapanıyor. Logda `FeedCardLayoutPatch` ("Feed card layout") ve `ClassicSubscriptionsLayoutPatch`
  var; bizim yamalar yalnızca overlay çiziyor. Kullanıcıdan ilgili ayarları kapatıp denemesi istendi.
- **Sorun 2 (araştırılacak, log gerekli):** İngilizce/Rusça uygulama dilinde açılışta Daha sonra izle butonu ve RYD
  beğeni rozeti bazen hiç görünmüyor, birkaç kez çıkıp girince düzeliyor; Türkçede yok. Şüphe: öğrenilmiş menü butonu
  açıklama kalıbı (`morphe_feed_menu_button_description`) dile bağlı; dil değişince eşleşmiyor olabilir.
- **Sorun 3 (araştırılacak):** Abonelikler akışında uygulamada uzun kalınca iki içerik arası boşluk kapanıyor,
  yeniden başlatınca düzeliyor. Kaynağı belli değil.
- **Sorun 4:** RYD beğeni rozetinde nadiren titreme (bizim RYD eklememiz, fork `dev` `28efd7a4`).

### 2026-10-29: Download post images: kararsız eşleşme düzeltmesi

- **Durum:** Tamamlandı, PR hazır (kullanıcı açacak).
- **Belirti:** Birçok resimli gönderide buton/menü öğesi çıkmıyor (BBC Mundo: uzun metin + birkaç 4:5 resim, onlarca
  gönderiden birkaçında; Netflix Korea; akışta çıkan buton gönderi açılınca (1:1 resimler) yok).
- **Kök neden (tahmin):** `ProtoNode` satır sonu içeren metinleri metin saymıyor; çok paragraflı gönderilerin asıl metni
  kaydedilmiyordu. Eşleşme kısa metinlere (kanal adı vb.) kalıyor, kanal sayfasında/açık gönderide kanal adı birden çok
  gönderide geçtiği için AMBIGUOUS oluyor.
- **Düzeltme:** `ProtoNode.getMultiLineText()` (yerinde bayt taraması, mesaj etiketiyle başlayanlar hariç) ve
  `ProtoNode.texts()` (metin alanları + satır sonlu metinler, sırayla); `PostImageDownloadPatch` artık bu listeyi kullanıyor.
- **Dal:** `fix/post-image-download` (upstream `dev` `de2d7e94` üzerinde, commit `93029b31`). Derleme kontrolü run 40906549850.
- **Test:** dal `test/post-fixes-dev11` (= `test/post-translate-dev11` + bu düzeltme), youtube-morphe run 40906555399.
- **Test 1 (2026-10-29):** Kullanıcı onayladı: BBC, Netflix, TRT1 vb. yüzlerce gönderide akışta ve kanal sayfasında
  buton ve menü var, indirilen resimler doğru. Tek istisna: yalnızca tek emoji metinli resimli gönderi (emoji 2-3
  karakter, MIN_TEXT_LENGTH=4 altında; eşleşme için skor ≥2 gerekiyor). Düzeltme `7f7db1ea`: yalnızca emoji/sembol
  (harf/rakam yok, en az bir So karakteri) içeren kısa metinler de sayılıyor. Test APK: youtube-morphe run 40911435183.
  Kullanıcı: mevcut hâli bozmadan çözülemiyorsa olduğu gibi kalabilir. PR'da iki commit tek commit'e sıkıştırılacak.
- **Test 2 + PR (2026-10-29):** Kullanıcı onayladı (emojili gönderi dahil hepsi çalışıyor). Upstream `dev` `de2d7e94`
  üzerinde tek commit `01b648cf`, `fix/post-image-download` force-push. Kullanıcıya karşılaştırma bağlantısı verildi,
  PR'ı kendisi açacak. Sıradaki: Feed video actions (gömülü videoda Daha sonra izle butonunun yukarı kayması), sonra RYD.

### 2026-10-29: YouTube "Translate posts" yaması (gönderi çevirisi)

- **Durum:** İlk sürüm yazıldı, cihazda henüz test edilmedi. PR metni kullanıcı "her şey tamam" diyene kadar verilmeyecek.
- **Dal:** `feat/post-translate`, upstream `dev` (`2b92ceb2`) üzerinde, commit `d3d41312`.
- **Test derlemesi:** youtube-morphe run 40867787486 (`patches_source=RAMiK4/morphe-patches@feat/post-translate`,
  publish kapalı, artifact `test-build`). Derleme kontrolü: morphe-patches run 40867761359.
- **Ne yapıyor:** Metinli gönderilerin ⋮ menüsüne "Translate" ekler; çeviri (paylaşılan `TextTranslator`, gtx)
  metnin Litho text drawable'ına yeni bir StaticLayout verilerek yerinde gösterilir (aynı satır sayısı, sığmazsa "…").
  Tekrar menüde "Show original". Litho drawable'ı yeniden bağlarsa `FeedVideoCardsPatch.onRootLaidOut` üzerinden
  çeviri yeniden uygulanır; Litho metni yeniden oluşturursa `hookLithoSpannableString` ile çeviri döner.
  Çeviri alınamazsa metin Google Translate'e (ACTION_PROCESS_TEXT), yoksa paylaşım menüsüne gönderilir.
  Drawable bulunamazsa çeviri diyalogda gösterilir. Ayarlar: Feed ekranı, aç/kapat + hedef dil (varsayılan uygulama dili).
- **Nasıl buluyor:** Gönderi elemanının (identifier'da "post") tüm metinleri (satır sonlu olanlar dahil, ProtoNode
  bunları metin saymıyor) saklanır; kesik metin başlangıcıyla eşleştirilir. Gönderi metni = başlık satırının
  (en üstteki metin: kanal adı/tarih) altındaki ilk eşleşen metin. Menü butonundan yukarı doğru host'lar taranır (raflar için).
  Text drawable'lar ComponentHost alanlarında yansıma ile (BFS, derinlik 5, en çok 2000 nesne) aranır.
- **Belirsizlikler:** Text drawable'ın alanları (Layout/CharSequence) bulunabiliyor mu; başlık sezgisi doğru mu
  (yalnızca görselli gönderide öğe çıkmamalı); yerinde çevirinin kaydırınca korunması.
- **Test dalı:** upstream `dev` ucundaki yayınlanmamış "Series tracking" değişikliği youtube-morphe'de yamalamayı
  bozuyor (run 40867787486, `HistoryPatch.kt:112` ClassCastException; bizim yamayla ilgisi yok). Test için commit'ler
  `v1.49.0-dev.11` üzerine taşındı: dal `test/post-translate-dev11`.
- **Test 1 (run 40869591813):** Menüde "Translate" çıkıyor, ama İngilizce/Türkçe/Rusça her gönderide "The post is
  already in the translation language". Muhtemel sebep: başlığın ikinci satırındaki tarih ("1 gün önce", uygulama dilinde)
  gönderi metni sanılıyordu. Düzeltme `b039ec9f` (feat dalında; test dalında da): rakam içeren ≤30 karakterlik metinler
  (tarih, sayaç) aday değil. Test APK: youtube-morphe run 40871795768.
- **Test 2 (run 40871795768):** Çeviri çalışıyor, metin yerinde değişiyor. Sorun: çeviri koyu/siyah renkte çiziliyordu
  (YouTube rengi paint'e değil ForegroundColorSpan'e veriyor). Düzeltme `7a1eb089` (feat dalı; test dalında da):
  orijinal metnin tümünü kaplayan stil span'ları (link/görsel hariç) çeviriye kopyalanıyor, yoksa ilk harfin rengi.
  Test APK: youtube-morphe run 40874188309.
- **Test 3 (run 40874188309, 2026-10-29):** Kullanıcı onayladı: renk doğru, kaydırınca çeviri kalıyor, metinsiz/yalnız
  emojili gönderilerde öğe çıkmıyor. PR dalı `feat/post-translate` (`d3d41312`, `b039ec9f`, `7a1eb089`). PR metni için
  kullanıcının "her şey tamam" demesi bekleniyor.
- **PR hazır (2026-10-29):** Kullanıcı "her şey tamam" dedi. Upstream `dev` force-push ile yeniden yazılmıştı; değişiklikler
  yeni `dev` (`f049c91c`) üzerine tek commit `c97cc4ef` olarak taşındı (teşhis için eklenen debug yol kaydı çıkarıldı),
  `feat/post-translate` force-push. Kullanıcıya karşılaştırma bağlantısı verildi, PR'ı kendisi açacak.
- **Sıradaki işler (kullanıcının kararı):** aşağıdaki üç sorun bizim yamalarımızda düzeltilecek: Download post images,
  Feed video actions ve Return YouTube Dislike'a bizim eklediğimiz özellik (fork `dev`'deki `28efd7a4`).
- **Kullanıcının bildirdiği başka yamalardaki sorunlar (bu PR'ın konusu değil):** (1) Download post images: birçok resimli
  gönderide buton/menü öğesi bazen çıkmıyor, sonraki kontrolde çıkıyor (eşleşme kararsız). (2) Gömülü videolu gönderilerde
  video kartındaki Daha sonra izle butonu (Feed video actions) yukarı kayıp gönderinin ⋮ menüsünün üstüne biniyor
  (Yandex, Honor kanalları). (3) Aynı kartlarda beğeni rozeti nadiren titriyor (Feed engagement counts / RYD).
- **Debug log satırları:** "Post text:", "Other post text:" (yol bilgisiyle), "Translation to .. is the same text", "Text drawable ... layout: ... text: ...",
  "The translation can not be shown in place", "Replaced post text with its translation".
- **Dosyalar:** `PostTranslatePatch.java` (yeni), `FlyoutUtils.java`, `FeedVideoCardsPatch.java`, `Settings.java`,
  `patches/.../interaction/posttranslate/PostTranslatePatch.kt` (yeni), `strings.xml`, `arrays.xml`.

### 2026-10-26: YouTube "Channel search" yamasına gönderi araması

- **Durum:** Upstream `dev` (`f4c1f84`, 1.49.0-dev.6) üzerinde ilk test derlemesi hazır, cihazda henüz test edilmedi.
- **Dal:** `feat/channel-search-posts`. **Derleme:** run 40233263047 (artifact `patches-1.49.0-dev.6.mpp`):
  https://github.com/RAMiK4/morphe-patches/actions/runs/40233263047
- **Ne yapıyor:** Kanal araması panelinde sıralama butonunun soluna "Videos | Posts" seçicisi. Gönderiler
  modunda iki kaynak birleşir: (1) kanal arama sekmesi yanıtındaki gönderiler (`backstagePostRenderer` /
  `postRenderer`, video aramasıyla aynı istekten toplanıyor, aranan kelimeleri içerenler gösteriliyor);
  (2) Gönderiler sekmesi (WEB istemcisi, oturumsuz) en fazla 60 sayfa taranıp metinde arama yapılıyor.
  Kart: görsel (çoklu görselde sayı rozeti), eşleşmeden kısa önceden başlayan metin, aranan kelimeler kalın,
  tarih ve beğeni. Dokununca `youtube.com/post/<id>` uygulama içinde açılır. Seçilen mod sonraki aramada korunur.
  Türkçe I/ı/İ/i farkı yok sayılıyor.
- **Test 1:** Uygulama açılışta çöküyordu. Sebep: `ChannelSearchPatch` açılışta yükleniyor ve yeni `ResultMode`
  enum'u sınıf yüklenirken `sf(..).toString()` ile string okuyordu. Düzeltme: mod adı gösterilirken okunuyor.
  Yeni derleme run 40235264010.
- **Test 2:** Düzeltmeye rağmen açılışta çökme sürüyor. Kullanıcı olmazsa geri alınmasını istedi (2026-10-26).
  Kontrol için değişikliksiz upstream `dev` derlendi: dal `test/upstream-dev-control`, run 40239204971.
  O da çökerse sorun upstream 1.49.0-dev.6'da; çökmezse bizim değişiklikte (crash log gerekli).
- **Kontrol sonucu:** Değişikliksiz upstream `dev` (1.49.0-dev.6) de kullanıcının cihazında açılışta çöküyor; sorun
  bizim kodda değil. Muhtemel sebep: 1.49 dev'leri Patcher 2.0'a geçti (`0d5663d38`), kullanıcının Manager'ı uyumsuz olabilir.
  Test için özellik `v1.48.0` üzerine taşındı: dal `test/channel-search-posts-1.48`, run 40260173537
  (artifact `patches-1.48.0.mpp`). PR için yine upstream `dev` dalı (`feat/channel-search-posts`) kullanılacak.
- **Düzeltme (teşhis):** Kullanıcı resmi v1.49.0-dev.6 ile sorunsuz; yalnızca bu oturumdaki derlemeler çöküyor. Sebep:
  derlemeler upstream `dev` ucundan (`f4c1f84`) alınmıştı, bu uç dev.6'dan sonra gelen 11 yayınlanmamış commit içeriyor;
  çökme muhtemelen onlardan. Özellik `v1.49.0-dev.6` etiketine taşındı: dal `test/channel-search-posts-dev6`,
  run 40264042853. (1.48 tabanlı `test/channel-search-posts-1.48` da duruyor.)
- **dev.6 tabanlı derleme de (Manager ile yamalanınca) çöktü.** Kullanıcının sorunsuz release'leri `RAMiK4/youtube-morphe`
  iş akışında Morphe CLI ile derleniyor; Manager değil. Muhtemel sebep Manager + 1.49 (Patcher 2.0) uyumsuzluğu.
  `youtube-morphe` release.yml'e isteğe bağlı `patches_source` (owner/repo@dal, yalnız test, yayınlamaz) eklendi;
  `test/channel-search-posts-dev6` ile test APK'sı: run 40266898459 (artifact `test-build`, iki varyant, kullanıcının anahtarıyla imzalı).
- **Test 3 (youtube-morphe CLI derlemesi):** Açıldı, çalışıyor; karta dokununca gönderi açılıyor. Sorun: en fazla 3-4
  gönderi. Actions'ta prob (çıktı dala commit edilerek okundu; Actions log blob'u bu ortamdan 403): MWEB arama sekmesi
  hiç gönderi döndürmüyor; Gönderiler sekmesinde son `continuationItemRenderer` başlıktaki "Hakkında" paneline ait,
  bu yüzden tarama 1. sayfada bitiyordu. Doğru token ile beIN SPORTS'ta 40 sayfa/398 gönderi, ~7 sn.
  Düzeltme: sonraki sayfa yalnızca `contents`/`onResponseReceived*` içinden (header, engagementPanel, gönderi
  thread'leri hariç); arama sekmesi kaynağı kaldırıldı (ChannelSearchRequest upstream hâline döndü);
  gönderiler için En yeni/En eski sıralaması. Test APK: youtube-morphe run 40270404802.
- **Not:** Kullanıcının sorunsuz derlemeleri `youtube-morphe` iş akışında (Morphe CLI). Test için bundan sonra
  `patches_source=RAMiK4/morphe-patches@<dal>`, publish kapalı. Manager ile yamalanan Actions `.mpp`'leri çöküyordu.
- **Test 4 (2026-10-26):** Kullanıcı onayladı: çok sayıda sonuç, En yeni/En eski çalışıyor, son ~3-4 ayın gönderileri
  (sekme ~400 gönderide bitiyor). PR için hazır: `feat/channel-search-posts` upstream `dev` (`e32b05c66`) üzerinde tek
  commit `ea883c862`, derleme run 40272086656 başarılı. Kullanıcı PR'ı kendisi açacak.
- **youtube-morphe:** `patches_source` ile yapılan test derlemeleri artık yalnızca BBK Clone (hiby) varyantını derliyor.
- **Belirsizlikler:** MWEB arama sekmesinin gönderi döndürüp döndürmediği; Gönderiler sekmesi parametresi
  (yanıttaki sekmelerden yedek okuma var); `/post/` bağlantısının uygulama içinde açılması.
- **Debug log satırları:** "Channel search renderers", "Fetched channel search ... posts=", "Posts tab renderers",
  "Searched posts tab", "Post results: search tab=.. posts tab=..".
- **Dosyalar:** `ChannelSearchPatch.java`, `utils/requests/ChannelPostsSearchRequest.java` (yeni),
  `ChannelSearchRequest.java`, `ChannelSearchRoutes.java`, `strings.xml`.

### 2026-10-23: Quick download menu ve Search comments PR'larının çakışmaları

- Upstream `dev` (`71275419c`) Patcher 2.0'a geçti ve bazı yardımcı fonksiyonlar `app.morphe.util`'den
  `app.morphe.patcher.util`'e taşındı (getReference, findFreeRegister, registersUsed, cloneParameters,
  returnEarly, numberOfParameterRegisters vb.). Yeni dallarda bu importlar `app.morphe.patcher.util.*` olmalı.
- Quick download (`feat/external-downloader-quick-download`): `dev` birleştirildi (`588c947bc`),
  DownloadsPatch.kt import çakışması çözüldü.
- Search comments (`ccr-511e3576-s4c9y4`, Liso'nun 2 commit'i dahil): `dev` birleştirildi (`71796e585`),
  AskFlyoutMenuPatch.kt import çakışması (Liso `addBridge`'i Bridge.kt'ye taşımıştı) çözüldü,
  SearchCommentsPatch.kt'deki `getReference` importu güncellendi.
- Fork'ta Actions "Workflows on this fork have been disabled" ile kapanmıştı; kullanıcı Actions sekmesinden
  yeniden açtı (2026-10-23). İki dal Patcher 2.0 ile derlendi: run 39901166108, 39901168271 (başarılı).
- Download post images: upstream'in tablet menü düzeltmesi (`71275419c`) FlyoutUtils'e `contentView`
  değişkeni ekledi, bizimkiyle çakışıp derlemeyi bozuyordu. Dala `dev` birleştirildi (`9a281af55`) ve
  düzeltildi (`8cd67c019`); run 39901831610 başarılı.
- Ortak test dalı `test/all-prs` (upstream dev + üç PR, yalnızca test): run 39901829079 başarılı.
- Silinemeyen geçici dallar: `test/feat-external-downloader-quick-download-on-dev`, `test/ccr-511e3576-s4c9y4-on-dev`.

### 2026-10-23: YouTube "Download post images" yaması

- **Durum:** Upstream `dev` (`e8c520c`) üzerinde. Test 1: buton ve menü hiç görünmedi. Debug log gösterdi:
  görseller bulunuyor, ama kesik ("…Devamını okuyun") ve bağlantılı post metinleri eşleşmiyordu; Paylaş
  açıklaması "Paylaş" iken yalnızca "Share" aranıyordu; Paylaş'ın solunda Beğenme butonu var.
  Düzeltme `d246fa3`: kesik metin başlangıç eşleşmesi, görünüm açıklamaları da metin sayılıyor,
  Paylaş etiketi framework `share` string'inden; yer yoksa buton satırın son butonundan sonra.
  Test 2: görseller artık menüde bulunuyor ama menü öğesi görünmüyor (hata yok, FlyoutUtils muhtemelen -1);
  framework `share` string'i de bulunamadı. Paylaş butonu Litho'da `post_share_button.eml` (a11y id yok).
  Düzeltme `9ef840b`: Paylaş metni elementte `share_button` tanımlayıcısından sonraki metinlerden öğreniliyor;
  menü öğesi eklenemezse menü görünüm ağacı loga yazılıyor.
  Test 3: elementte Paylaş metni yok (öğrenilen aday çıkmadı). Gönderi menüsü PopupWindow: içerik görünümü →
  dikey LinearLayout → RecyclerView (video menüsünden bir katman az), FlyoutUtils kabı bulamıyordu.
  Düzeltme `babbbe8`: FlyoutUtils bu düzeni de tanıyor; Paylaş metni, adında "share" geçen uygulama
  string kaynakları taranarak bulunuyor (bir kez, arka planda).
  Test 4: çalışıyor; kalite iyi, GIF gerçek GIF iniyor. İstekler: alttaki buton tek (görünen) görseli
  indirsin; bazı gönderilerde seçenek yok (post_shelf_slim rafları atlanıyordu, bazı metinler birebir
  eşleşmiyordu). Gömülü video kapağı/anket görselleri konusunda kullanıcıya a/b/c seçeneği soruldu.
  Düzeltme `290bf9e`: buton karuseldeki en görünür öğeyi indiriyor (kaydırma ofseti / öğe aralığı);
  raflar avatar URL'lerinden gönderilere bölünüyor; metinler boşlukları normalize edilerek ve
  başlangıçlarıyla eşleşiyor.
  Karar (kullanıcı): şimdilik yalnızca resim gönderileri; anketler ve gömülü videolu gönderiler hariç.
  Düzeltme `23ec182`: yalnızca `images_post*` elementleri; options/poll/videos/shared post ve `/vi/`
  video kapağı içerenler eleniyor (raf parçalarında da).
  Test 5: kullanıcıya göre istediği gibi çalışıyor, yalnızca arada bazı gönderilerde çıkmıyor; hazır kabul etti.
  Son hâl: tanılama logları kaldırıldı, eşleşmeyen Paylaş butonlu kökler yeniden deneniyor; tek commit'e
  sıkıştırıldı (`472b09e`, upstream `dev` `e8c520c` üzerinde, force-push). Derleme run 39869167504 başarılı.
- **Dal:** `feat/post-image-download` (commit `472b09e`).
- **Derleme:** run 39869167504 (artifact `patches-1.48.0.mpp`):
  https://github.com/RAMiK4/morphe-patches/actions/runs/39869167504
- **PR:** Kullanıcı upstream'e açtı (2026-10-23, "Generated with Claude Code" satırı silinerek).
  PR numarası henüz kaydedilmedi; gelince dosya başlıklarındaki bağlantıya eklenebilir.
- **Ne yapıyor:** Resimli/GIF'li gönderilerde Paylaş butonunun hemen soluna bir indirme butonu çizer
  (kök host overlay'i, dokunma `dispatchTouchEvent` kancasıyla) ve gönderinin menüsüne "Download images"
  ekler. İkisi de gönderideki tüm görselleri `=s0` (orijinal boyut) ile Pictures/YouTube'a kaydeder;
  dosya türü baytlardan bulunur (gif/webp/png/jpg). Ayar varsayılan açık (Feed ekranı).
- **Nasıl buluyor:** Element ayrıştırılırken tanımlayıcısında "post" geçen (shelf olmayan) elementlerdeki
  ggpht/googleusercontent görsel adresleri alınır; avatar/emoji (`-k-`, `no-rj`, <200 px) elenir.
  Gönderinin metinleri görsellere eşlenir (FeedVideoCardsPatch ile aynı yöntem). Paylaş butonu içerik
  açıklamasıyla bulunur (YouTube `share` string kaynağı + "Share").
- **Dosyalar:** `extensions/.../patches/PostImageDownloadPatch.java`, `FlyoutUtils.java` (menü),
  `FeedVideoCardsPatch.java` (kök host çağrısı), `Settings.java` (`POST_IMAGE_DOWNLOAD`), `strings.xml`,
  `patches/.../interaction/postimages/PostImageDownloadPatch.kt`,
  `patches/src/main/resources/postimagedownload/drawable/morphe_post_image_download.xml`.
- **Belirsizlikler (test edilecek):** Gönderi elementinin görsel adreslerini içerip içermediği, Paylaş
  butonunun açıklaması, butonun solunda boşluk olup olmadığı, `=s0`'ın GIF'i animasyonlu verip vermediği.
  Sorunda debug log: "Post element", "Not a post element", "Share button not found" satırlarına bakılır.

### 2026-10-22: YouTube "Search comments" yaması

- **Durum:** Upstream `dev` (1.48.0-dev.18, `a6fdc2f1`) üzerinde. İki cihaz testi yapıldı, bulunan sorunlar düzeltildi.
  Son sürüm (`0b2bccb7`) henüz cihazda test edilmedi.
- **Dal:** `ccr-511e3576-s4c9y4` (son commit `6c98d5bb`; yazar RAMiK4, mesaj sonları `Co-Authored-By: Claude` olarak yeniden yazıldı, kod `0b2bccb7` ile aynı).
- **Derleme:** Son başarılı derleme run 39733975757 (artifact `patches-1.48.0-dev.18.mpp`):
  https://github.com/RAMiK4/morphe-patches/actions/runs/39733975757
  Kod değişmedikçe yeniden derlemeye gerek yok.
- **Test 1 → düzeltme `36158645`:** Eşleşen yorumlarda yalnızca metin kalıyordu, eşleşmeyenlerde "N yanıt" kalıyordu.
  Sebep: Litho her iç bileşeni kendi buffer'ıyla değerlendiriyor. Karar artık yorumun en dıştaki bileşeninde
  bir kez veriliyor (ThreadLocal yol öneki takibi), iç bileşenler aynı kararı izliyor.
- **Test 2 → düzeltme `0b2bccb7`:** Yorumlar artık tam görünüyor ve eşleşmeyenler kayboluyor, ama bazen
  "N yanıt" göstergesi kalıyordu (dokununca yalnızca eşleşen yanıtlar açılıyor, bu davranış kabul edildi).
  Litho tek iş parçacığında çalışıyor; yanıt satırı yorumundan ayrı yerleşebiliyor. Yanıt satırı artık
  yorumuna ortak uzun kimliklerle (yorum kimliği, yanıt belirteci, 24+ karakter) bağlanıyor; bağlı yorum
  görünürse yanıt hep görünür; kimlik yoksa sıraya dayalı yedek yöntem. Ayrıca Türkçe I/ı/İ/i farkı yok
  sayılıyor (Türkçe cihazda "IPHONE" bulunamıyordu) ve tırnaklı ifade araması eklendi. Saf mantık 17
  senaryoluk yerel testle doğrulandı.
- **Bilinen sınır:** Arama ham buffer'da yapıldığı için arayüz metinleriyle (ör. "yanıt") eşleşen kelimeler
  her yorumla eşleşebilir. Debug log için: Ayarlar → Debugging → Enable debug logging → Export debug logs.
- **Ne yapıyor:** Yorum panelinin başlığına, kapatma butonunun soluna bir arama butonu ekler.
  Aranan kelimelerin hepsini içermeyen yorumlar (`comment_thread.eml`) yüklenirken Litho filtresiyle gizlenir.
  Arama yalnızca yapıldığı videoda geçerlidir.
- **Dosyalar:**
  - `patches/.../youtube/interaction/searchcomments/SearchCommentsPatch.kt`, `Fingerprints.kt`
  - `extensions/youtube/.../patches/components/CommentsSearchFilter.java`
  - `extensions/youtube/.../settings/Settings.java` (`SEARCH_COMMENTS`)
  - `extensions/youtube/.../shared/EngagementPanel.java` (`getLastOpenedPanelId()` eklendi;
    upstream `getCurrentOpenedPanels()` metodunu kaldırmıştı)
  - `strings.xml`, `patches/src/main/resources/searchcomments/drawable/morphe_search_comments_button.xml`
- **Bilinen sınırlar:** Arama sonradan yüklenen yorumlara uygulanır (sıralama değiştirilmeli ya da yorumlar yeniden açılmalı).
  Başlık düzeni yalnızca LinearLayout ve RelativeLayout için destekleniyor.
  Yorum paneli, panel kimliğinde "comment" geçtiği varsayılarak tanınıyor.
- **Test 3 (`0b2bccb7`):** Sorun yok. Nadir aramalar (tırnaklı ifade, 3+ kelime) yavaş: YouTube daha çok sayfa
  indirmek zorunda kalıyor; filtre maliyeti değil, normal kabul edildi.
- **PR:** https://github.com/MorpheApp/morphe-patches/pull/3942 (upstream `dev`, kullanıcı açtı, 2026-10-22).
  Experimental v21.42.241 üzerinde test edildi. Commit yazarları Claude'dan RAMiK4'e çevrildi, mesaj sonlarındaki model adı ve oturum bağlantısı kaldırıldı (force-push).
  Upstream CI (Build pull request) üç push'ta da başarılı (run #5942-#5944). İnceleme yorumu henüz yok.
- **Sıradaki adım:** Bizim taraftan tamam (CI geçti, çakışma yok). Bakımcı incelemesi bekleniyor; yorum gelirse düzeltme.

### Not: fork `dev` dalındaki fazladan commit'ler

Fork'un `dev` dalında upstream'de olmayan 2 commit var (2026-10-22 itibarıyla):
`28efd7a4` (Return YouTube Dislike: inset thumbnail ve kanal gönderilerinde beğeni sayısı) ve
`d8d3286f` (Feed video actions: yatay ızgarada göster). Kullanıcının kendi değişiklikleri olup olmadığı ve
çalışma dallarına katılıp katılmayacağı henüz netleşmedi.
