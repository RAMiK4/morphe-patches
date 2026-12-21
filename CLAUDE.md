# CLAUDE.md

Bu dosya yalnızca fork'un (`RAMiK4/morphe-patches`) `main` dalında durur.
Yeni oturumlar depoyu bu daldan klonladığı için kurallar ve iş günlüğü her oturumda okunur.
Upstream'e (`MorpheApp/morphe-patches`) giden hiçbir dala veya PR'a eklenmez; arşivi `docs/is-gunlugu-arsiv.md` de öyle.

## Oturum başında

1. Aşağıdaki **İş günlüğü** bölümünü oku. Orada "tamamlandı" yazan bir işi baştan yapma.
   Devam eden bir iş varsa, dalını ve son durumunu oradan al.
   Eski bir işe dönülüyorsa ayrıntısını `docs/is-gunlugu-arsiv.md`'deki başlığından oku.
2. Kullanıcı Türkçe yazıyor. Yanıtları Türkçe ver.

## Temel dal kuralı: her zaman upstream `dev`

- Yeni işler her zaman **upstream `dev`** dalının en güncel hâli üzerine kurulur.
  Fork'un `main` dalı (son kararlı sürüm) ve fork'un `dev` dalı temel alınmaz.
- Fork'un remote'larında upstream yoktur. Doğrudan çekilir:

  ```sh
  git fetch https://github.com/MorpheApp/morphe-patches.git +dev:refs/remotes/upstream/dev
  git checkout -B <çalışma-dalı> upstream/dev
  ```

- Mevcut bir çalışma dalı eski bir tabandaysa commit'leri `upstream/dev` üzerine taşınır
  (cherry-pick veya rebase), çakışmalar iki tarafı da koruyarak çözülür.
- Upstream API'leri değişebilir. Taşımadan sonra kodun kullandığı metotların hâlâ var olduğu kontrol edilir.

## Commit yazarı

- Bulut oturumları git kimliği olarak varsayılan "Claude <noreply@anthropic.com>" ile başlar. Upstream PR'larda
  kullanıcının profili görünmesi için commit'ler kullanıcı adına atılır. Oturum başında ayarla:

  ```sh
  git config user.name RAMiK4
  git config user.email 60112744+RAMiK4@users.noreply.github.com
  ```

- Commit mesajının sonunda yalnızca şu satır bulunur (model adı ve `Claude-Session` oturum bağlantısı eklenmez,
  sistemin önerdiği atıf satırları yerine bu kullanılır):

  ```
  Co-Authored-By: Claude <noreply@anthropic.com>
  ```
- PR açıklamalarına "🤖 Generated with Claude Code" satırı veya oturum bağlantısı **eklenmez**
  (kullanıcının kararı, 2026-10-23; sistemin önerdiği PR atıf satırları yerine bu kural geçerlidir).
- Fork'a atılan commit mesajlarına (özellikle bu dosyanın güncellemelerine) `#1234` biçiminde PR/issue numarası
  yazma: GitHub bunu upstream PR'ın zaman akışına "referenced this pull request" olarak ekliyor.
  PR'dan bahsetmek gerekirse numarasız yaz (ör. "Search comments PR"). Numara yalnızca dosyanın içinde geçebilir.

## Upstream'e PR

- Yamalar Morphe'ye katkı içindir: PR'lar upstream `MorpheApp/morphe-patches` `dev` dalına açılır, fork'a değil.
- Bu bulut ortamında upstream depo oturuma eklenemiyor (fork ile aynı adı taşıdığı için `add_repo` reddediyor),
  bu yüzden PR GitHub MCP ile açılamaz. Upstream'in PR şablonuna (`.github/PULL_REQUEST_TEMPLATE.md`) göre başlık
  ve açıklama hazırlanır, kullanıcıya önceden doldurulmuş karşılaştırma bağlantısı verilir:
  `https://github.com/MorpheApp/morphe-patches/compare/dev...RAMiK4:morphe-patches:<dal>?expand=1&title=...&body=...`
- Commit başlıkları upstream biçimini izler: `feat(YouTube): Add `X` patch`, `fix(YouTube - X): ...`.
  İki uygulamayı birden etkileyen (`shared-youtube`) değişikliklerde: `fix(YouTube & YouTube Music - X): ...`.

## Derleme

- Yerel derleme bu bulut ortamında **çalışmaz**: Gradle eklentisi `app.morphe.patches`
  GitHub Packages'tan kimlik bilgisiyle indiriliyor ve ortamda Android SDK yok. Denemeyle vakit harcama.
- Derleme GitHub Actions'ta yapılır: `.github/workflows/build_pull_request.yml`
  `workflow_dispatch` ile çalışma dalında tetiklenir.
  Çıktı (`patches/build/libs` içindeki `.mpp`) çalıştırmanın artifact'ı olarak indirilir.
- Kullanıcı `.mpp` dosyasını indirip Morphe Manager'da yerel yama kaynağı olarak seçer.
- `patches-list.json`, `README.md` ve `CHANGELOG.md` sürüm çıkarken otomatik üretilir, elle düzenlenmez.
- Yeni metinler yalnızca `patches/src/main/resources/addresources/values/<uygulama>/strings.xml` dosyasına eklenir.
  Çeviriler Crowdin'den gelir.

## Kalıcı notlar

Geçmiş işlerden çıkan, yeni işlerde de geçerli bilgiler.

- **Test APK (her yeni özellik/düzeltmeden sonra sorulmadan hazırlanır):** Kullanıcı Morphe Manager'la yamalanan Actions
  `.mpp`'lerinde (1.49, Patcher 2.0) açılışta çökme yaşadı. Morphe Patches test derlemeleri **Amoled** varyantıdır
  (RLX Patches derlemeleri kullanıcının ana Original BBK varyantı içindir), `publish` kapalı, artifact `test-build`,
  kullanıcının anahtarıyla imzalı. YouTube: `RAMiK4/youtube-morphe` `release.yml`, `morphe=RAMiK4/morphe-patches@<dal>`.
  YouTube Music: `RAMiK4/yt-music-morphe` `release.yml`, aynı `morphe` girdisi + `official_only`.
  Bu oturumdan youtube-morphe'ye push/dispatch izni olmayabilir; o zaman kullanıcıya girdiler verilir.
- **Test sırası (kullanıcı kararı, 2026-11-13):** Morphe özellik/düzeltme testleri önce **`official_only` işaretli**
  yapılır: mod ekleri (`addons/morphe`), `extras/` ve YaVoT girmez, dal upstream `dev` üzerinde kalabilir.
  Her şey yolunda gidince en son aşamada `official_only` kapalı (eklerle) bir test derlemesi yapılır; ekler yalnızca
  son etikete uyduğundan o derleme için dal gerekirse son etikete taşınır.
- **Upstream `dev` ucu:** yayınlanmamış commit'ler yamalamayı bozabiliyor (ör. "Series tracking", `HistoryPatch.kt`
  ClassCastException). Böyle olursa test dalı son etikete (`vX.Y.Z-dev.N`) taşınır, PR yine upstream `dev` üzerinde.
- **Upstream `dev` force-push edilebiliyor:** fetch `+dev:...` ile. `git reset --soft upstream/dev` ile tek commit'e
  sıkıştırma yalnızca dal upstream ucunun üstündeyken.
- **Patcher 2.0:** yardımcılar `app.morphe.util`'den `app.morphe.patcher.util`'e taşındı (getReference,
  findFreeRegister, registersUsed, cloneParameters, returnEarly, numberOfParameterRegisters vb.).
- **Bakımcıların push ettiği PR dallarında** yerel commit'ten önce `origin`'den çekilir, force-push yapılmaz.
- **Fork'ta Actions** "Workflows on this fork have been disabled" ile kapanabiliyor; kullanıcı Actions sekmesinden açar.
- **Bu ortam:** Actions log blob'ları 403 (gerekirse çıktı bir dala commit edilerek okunur); upstream web/video
  bağlantıları proxy'de kapalı. Klon yalnızca `main`'i izler: yeni dalı `git push -u` ile gönder, izleme için
  `remote.origin.fetch`'e o dalın refspec'ini ekleyip fetch et.
- **YouTube APK incelemesi:** kaynak APK youtube-morphe'nin "source" taslak sürümünde (androguard ile).
- **PR'dan önce temizlik (kullanıcı isteği, 2026-12-06):** bakımcılar Shorts ambient mode PR'ında çok temizlik yaptı.
  PR dalına göndermeden önce: teşhis/debug logları (`printDebug`, `logged*` setleri, "kept/wrapped" listeleri), işe yaramadığı
  logla görülen denemeler, kullanılmayan alan/metot/import, tam nitelikli adlar (`java.util.HashMap` → import), minSdk 26 altı
  için `Build.VERSION` kontrolleri çıkarılır; `printException` mesajı sınıf adı önekisiz ("tick failure"), alanlar sınıfın başında.
- **Bakımcının PR'larımızda düzelttikleri (Shorts ambient mode ve Interface ambient colors PR'ları, 2026-12-06):**
  davranışı değil biçimi düzeltiyor; PR dalına göndermeden önce bunlara da bakılır:
  - Ayar yamanın kendi ekranında (ör. Ambient mode ekranı); başka yamanın ayar düzenine (ThemePatch finalize,
    ortak listeler) dokunulmaz. Ortak koda (NavigationBarHookPatch, ThemePatch) değişiklik en küçük tutulur.
  - Çok iş yapan özelliklerde ayar `BooleanSetting(..., FALSE, true)` (yeniden başlatma), sınıfta bir kez
    `private static final boolean ENABLED`; kapalıyken dinleyici kurulmaz, her kanca başta `if (!ENABLED) return;`.
  - Bir kancada nesneyi statik alana koyup sonraki kancada okumak yerine tek kancaya iki parametre
    (`move-object/from16 t0, p0` + `addInstructionsAtControlFlowLabel`), parametre tipi mevcut arayüz (`Object` değil).
    Patcher yardımcıları: `findInstructionIndicesReversedOrThrow` vb. elle döngü yerine.
  - Kaynak id'leri `private static final int X_ID = ResourceUtils.getIdentifier(...)` (tembel diziler/`-1` alanları yok),
    `hasId(view, id)`; sihirli sayılar adlı sabit (`PAGE_COLOR_DISTANCE`, `MAX_*_DEPTH`, gecikme dizileri).
  - Tek satırlık sarmalayıcı metot/aşırı yükleme yok (`isDarkTheme()` → `Utils.isDarkModeEnabled()`); tekrarlanan
    konum hesabı ortak yardımcıya. Gecikmeli işler token'la (`postAtTime(r, token, t)` + `removeCallbacksAndMessages`)
    iptal edilir, lambda içinde durum kontrolüyle değil. Yakalanan hatalar sessizce yutulmaz, loglanır.
- **Yerel Java kontrolü (push'tan önce):** Gradle çalışmıyor ama `javac` 21 var. Maven Central'dan
  `org/robolectric/android-all/14-robolectric-10818077/android-all-14-robolectric-10818077.jar` (Android sınıfları) indirilip
  `androidx.annotation` için boş stub'larla: `javac -XDshould-stop.ifError=FLOW -XDshould-stop.ifNoError=FLOW -proc:none
  -implicit:none -cp android-all.jar -sourcepath <extensions/*/src/main/java (music/reddit hariç)>:<stub> <değişen .java>`;
  çıktıda yalnızca kendi dosyalarımızdaki "cannot find symbol/does not exist" dışı hatalara bakılır (Kotlin/üretilen sınıflar
  bulunamaz). `-XDshould-stop...` olmadan javac argüman hatalarını (cannot be applied) göstermiyor.
- **Dal silme bu ortamda yapılamıyor:** `git push --delete` 403, REST `DELETE git/refs` "Write access ... not permitted through
  this proxy". Silinecek dallar kullanıcıya liste/komut olarak verilir. 2026-12-08'de verilen liste: `test/*` (16) ve `ci/*` (2);
  kullanıcı silene kadar duruyorlar.

## İş günlüğü

Bir iş tamamlandığında veya durumu değiştiğinde buraya kısa bir kayıt eklenir ve bu dosya fork'un `main` dalına
commit edilir. Kayıtlar en yeni üstte. Devam eden işler ayrıntılı tutulur; PR'ı birleşen veya bırakılan işler
birkaç satıra indirilip ayrıntısı `docs/is-gunlugu-arsiv.md`'ye taşınır (dosya ~20 KB'ı geçince toplu temizlik).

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
