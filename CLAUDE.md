# CLAUDE.md

Bu dosya yalnızca fork'un (`RAMiK4/morphe-patches`) `main` dalında durur.
Yeni oturumlar depoyu bu daldan klonladığı için kurallar ve açık işler her oturumda okunur.
Upstream'e (`MorpheApp/morphe-patches`) giden hiçbir dala veya PR'a eklenmez; arşivi `docs/is-gunlugu-arsiv.md` de öyle.

## Oturum başında

1. Devam eden işin dalını ve durumunu aşağıdaki **Açık işler** bölümünden al.
   Yeni bir işe başlamadan önce konuyu arşivde ara, yapılmış bir işi baştan yapma. Arşivi baştan sona okuma,
   yalnızca ilgili başlığı oku. Çalışma dallarında dosya bulunmaz, `main`'den okunur:
   `git show origin/main:docs/is-gunlugu-arsiv.md | grep -n '^### '`.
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

- **Test önce RLX'te (kullanıcı kararı, 2026-12-22):** özellik burada, upstream `dev` üzerindeki çalışma dalında yazılır
  (Morphe'nin paketleri ve metin dosyalarıyla, RLX kodu olmadan); telefondaki testler RLX Patches derlemesiyle yapılır.
  Böylece PR dalı baştan hazırdır, kod sonradan taşınmaz.
  1. `RAMiK4/rlx-patches` `main`'inden `test/<konu>` dalı açılır, özelliğin farkı uygulanır (her düzeltmede dal
     `main`'den yeniden kurulur, düzeltme her zaman önce buradaki çalışma dalına girer):
     `git diff --binary $(git merge-base <dal> upstream/dev) <dal> | git apply --3way --index`.
     Çakışırsa önce RLX en yeni Morphe sürümüyle senkronlanır (`rlx/scripts/merge_upstream.sh`, test dalında).
  2. Test APK'sı sorulmadan başlatılır: YouTube `RAMiK4/yt-morphe`, YouTube Music `RAMiK4/yt-music-morphe`
     `release.yml`, `rlx=test/<konu>`, `publish` = false (Original BBK varyantı, artifact `test-build`).
  3. Kullanıcı onaylayınca PR'dan önce bir kez saf Morphe ile denenir, çünkü bakımcılar RLX'siz dener:
     `morphe=RAMiK4/morphe-patches@<dal>`, `publish` = false (Amoled varyantı; YouTube Music'te `official_only` de
     işaretli). Sonra PR hazırlanır.
  4. Test dalı RLX `main`'ine birleştirilmez: özellik RLX'e Morphe senkronuyla gelir. Önce RLX'te yayınlamak
     kullanıcının ayrı kararıdır; bakımcılar kodu değiştirirse sonraki senkron çakışabilir.
  Actions `.mpp`'leri kullanıcının telefonunda Morphe Manager'la açılışta çöktüğü için test yolu bu APK'lardır. Oturumun
  RLX/yt-morphe izni yoksa `add_repo` ile istenir; olmazsa kullanıcıya girdiler verilir.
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
- **YouTube APK incelemesi:** kaynak APK yt-morphe'nin "source" taslak sürümünde (androguard ile).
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
- **Bakımcının PR 7097 ve 7098'de düzelttikleri (2026-12-25), PR'dan önce bakılacaklar:**
  - **Eski sürümler denenmez** (kullanıcının kararı, 2026-12-26): eski APK istenmez, PR bunun için beklemez. Yalnız en yeni
    desteklenen sürümle denenir, PR açıklamasında hangi sürümle denendiği yazar.
  - **Dayanıklı fingerprint:** derleyicinin sırasına bağlı filtre (`IF_EQZ` hemen ardından, dar `MatchAfterWithin`) yerine yapı
    (üst sınıf, çağrılan metot, `RETURN_VOID`). Kanca mümkünse metodun başına konur, gereken durum uzantıda tutulur.
  - **Aynı işi yapan yama aranır:** başka yamanın fingerprint'i veya kancası kullanılıyorsa kopyalanmaz, ortak yamaya
    (`misc/...`) ve ortak arayüze taşınır (7098: Android Auto ile `browseClientPatch`).
  - **Her kanca `try/catch` + `printException("<metot> failure")`**, arka plan işi ve `CompletableFuture` zinciri de. Yakalanıp
    0/null dönen hata da loglanır.
  - **Ayar kapalıyken hiçbir şey değişmez:** her giriş noktası, alan ataması dahil. Etkisiz kılan diğer ayarlar da (gizli gezinme
    çubuğu gibi) aynı sabitte.
  - **Kancanın parametresi varsayılmaz:** hangi değerlerle, hangi tiple ve null ile çağrıldığı tüm çağıranlardan kontrol edilir
    (7097: sekme kimliği yerine liste kimliği gelebiliyor; 7098: liste olmadan da çağrılıyor, cast yerine `instanceof`).
  - Betikle yapılan temizlikten sonra farkın tamamı okunur (7098'de `loaded = true;    }` aynı satırda kaldı).
- **Yerel Java kontrolü (push'tan önce):** Gradle çalışmıyor ama `javac` 21 var. Maven Central'dan
  `org/robolectric/android-all/14-robolectric-10818077/android-all-14-robolectric-10818077.jar` (Android sınıfları) indirilip
  `androidx.annotation` için boş stub'larla: `javac -XDshould-stop.ifError=FLOW -XDshould-stop.ifNoError=FLOW -proc:none
  -implicit:none -cp android-all.jar -sourcepath <extensions/*/src/main/java (music/reddit hariç)>:<stub> <değişen .java>`;
  çıktıda yalnızca kendi dosyalarımızdaki "cannot find symbol/does not exist" dışı hatalara bakılır (Kotlin/üretilen sınıflar
  bulunamaz). `-XDshould-stop...` olmadan javac argüman hatalarını (cannot be applied) göstermiyor. `-Xmaxerrs 100000`
  de gerekir (yoksa 100 hatada durur); çekirdek sınıflar için `morphe-extensions-library` aar'ının `classes.jar`'ı eklenir.
- **Dal silme bu ortamda yapılamıyor:** `git push --delete` 403, REST `DELETE git/refs` "Write access ... not permitted through
  this proxy". Silinecek dallar kullanıcıya liste/komut olarak verilir. 2026-12-08'de verilen liste: `test/*` (16) ve `ci/*` (2);
  kullanıcı silene kadar duruyorlar.
- **Stub metotlara yamalamada kod eklerken** yerel yazmaç varsayma: d8 fazladan yazmaç ayırmayabilir, `v0` parametrenin
  kendisi olur (VerifyError). Gereken değeri parametre olarak geçir.
- **Çizim:** yeniden çizim (invalidate) kararını veren durum, `draw`'ın erken döndüğü yolda da güncellenmeli; yoksa her
  karede yeniden çizim istenir.
- **PR açıklaması:** amaçla başlayan kısa giriş + incelemeye yarayan birkaç teknik madde. Kullanıcı çok sade metni
  amatörce buldu; ikon/ızgara gibi ayrıntılar da girmez.

## Açık işler

Burada yalnızca açık işler, iş başına birkaç satırla durur. Ayrıntı (test geçmişi, run numaraları, kod notları)
`docs/is-gunlugu-arsiv.md`'ye, en yeni üstte yazılır. PR birleşince veya iş bırakılınca satır buradan silinir,
arşive sonucu eklenir, sonraki işlerde de geçerli ders **Kalıcı notlar**'a girer. İkisi de fork'un `main` dalına
commit edilir. Listeye güvenmeden önce PR'ın durumu upstream'den kontrol edilir:
`git log refs/remotes/upstream/dev --oneline --grep="(#<numara>)"`.

- **Shorts arka planda oynatma (upstream issue 6134):** ekran kapanınca Shorts sesi sürer. Dal
  `feat/shorts-background-playback`, RLX test dalı `test/shorts-background-playback`. Kullanıcı b305'te tam ekran ve PiP'ten
  ekran kapatmayı doğruladı. Tanısız temiz sürüm b306 (run 52400946318) son testte. Yalnız 21.51+. Onaydan sonra yalın
  Morphe derlemesi ve PR metni.
- **Shorts duration (upstream issue 7046):** upstream PR 7249 açık, bakımcı incelemesi bekleniyor. Dal `feat/shorts-duration-badge`,
  ayar varsayılan açık (kullanıcının kararı). Kullanıcı b301'i onayladı. RLX test dalı `test/shorts-duration`, birleşince silinebilir.
- **Glass top bar (upstream issue 6922):** kullanıcı b298'i onayladı, kod sadeleştirildi ve güncel `dev` üzerine taşındı, PR metni
  verildi (PR'ı kullanıcı açar). Dal `feat/frosted-top-bar`. Sadeleştirilmiş kodun testi: RLX b299 (run 52283486728), yalın Morphe
  b300 (run 52283501362). 21.49 ve 21.50 denenmedi.
- **RLX VoT düzeltmeleri:** onaylandı, PR metni verildi. RLX dalı `fix/voice-over-per-video`. Birleşince `test/frosted-top-bar`
  dalı silinebilir. Eski `feat/use-morphe-yandex-voice-over` dalı kullanılmıyor, silinebilir.
- **YouTube Music geri tuşu Ana sayfayı açar:** upstream PR 7097 açık, bakımcı incelemesi bekleniyor. Dal
  `feat/music-back-opens-home`, ayar varsayılan kapalı. Bakımcı commit gönderdi, yerel commit'ten önce çekilir. Kullanıcı yalın Morphe ile onayladı.
- **YouTube Music Abonelikler sekmesi:** upstream PR 7098 açık, bakımcı incelemesi bekleniyor. Dal
  `feat/music-subscriptions-tab`, ayar varsayılan açık. Kullanıcı yalın Morphe ile onayladı. Bakımcı commit gönderdi, yerel commit'ten önce çekilir. Biri
  birleşince öbürü güncel `dev`'e göre kontrol edilir (aynı dosyalara dokunuyorlar).
- **Watch page ambient colors:** upstream PR 6834 açık, bakımcı incelemesi bekleniyor. Dal
  `feat/watch-page-ambient-colors`. Kullanıcı b267'yi onayladı.
- **Ana akışta gri kart gövdeleri:** şüpheli upstream `8c62f4886` (RenderNext); dev.13 + yalnız bu commit ile
  derleme yapılmadı. Güncel sürümde sürüp sürmediği bilinmiyor (arşiv: 2026-12-13, issue 6318).
- **Abonelikler'de uzun kalınca kartlar arası boşluk kapanıyor:** kaynağı belli değil, muhtemelen upstream
  "Feed card layout".
- **Tema yaması hariç tutulunca açılışta çökme (bir kullanıcı):** logcat gerekli.
- **Fork `dev` dalında upstream'de olmayan 2 commit:** `28efd7a4`, `d8d3286f`; ne yapılacağı belli değil.
