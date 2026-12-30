# ScanIn

ScanIn şirkətdaxili davamiyyət və tapşırıq izləmə sistemidir. İlkin istifadəçi sayı təxminən 50 işçidir. İşçilər və rəhbərlik tapşırıqları 1C-də yaradılır, ScanIn-ə ötürülür. ScanIn davamiyyəti və tapşırıq icrasını qeydə alır, nəticələri 1C-yə qaytarır. Vaxt hesablamalarında Bakı vaxtı (`Asia/Baku`) əsas götürülür.

## Sistem nələr edir

- İşçinin hesabını 1C-dən gələn işçi kodu və birdəfəlik aktivləşdirmə kodu ilə açır.
- Ofis QR kodu ilə giriş və çıxışı qeydə alır, ofis IP ünvanını yoxlayır.
- Səfər və kənar iş davamiyyətinə yer, GPS koordinatı və qeyd əlavə edə bilir.
- Tapşırığın başlanma, fasilə, davam və bitmə vaxtını, sərf olunan dəqiqələri izləyir.
- HR-ə günlük davamiyyət hesabatı, tapşırıq monitorinqi, işçi axtarışı və filtrləri, tarix aralığı üzrə CSV ixracı verir.
- 1C-dən işçi və tapşırıq alır, davamiyyət və tapşırıq nəticələrini 1C-yə qaytarır.

HR panelində işçi və rəhbərlik tapşırığı yaratmaq olmur. Bunlar 1C-də yaradılıb ScanIn-ə ötürülür. İşçi öz iş prosesi daxilində əlavə fəaliyyət qeydi aça bilər.

## Rollar və səhifələr

| Kim | Səhifə və icazə | Əsas iş |
| --- | --- | --- |
| İşçi (`EMPLOYEE`) | `/index.html`, `/tasks.html`, `/field.html` | Hesabı aktivləşdirmək və ya giriş etmək, davamiyyət yazmaq, öz tapşırıqlarını icra etmək |
| HR (`HR`) | `/hr.html`, `/api/hr/**` | Hesabat, işçi siyahısı və filtrlər, tapşırıq monitorinqi, 1C sinxronizasiya sorğusu |
| Admin (`ADMIN`) | HR paneli və HR API-ləri | HR əməliyyatları və ilkin admin hesabı |
| 1C inteqrasiyası | `/api/1c/**` | İşçi, tapşırıq və davamiyyət məlumatlarını mübadilə etmək |

| Ünvan | Məqsəd |
| --- | --- |
| `/` və `/index.html` | Aktivləşmə, giriş və ofis QR davamiyyəti |
| `/tasks.html` | İşçinin tapşırıqları və vaxt sayğacı |
| `/field.html` | Səfər və kənar iş davamiyyəti |
| `/hr.html` | HR idarəetmə paneli |
| `/swagger-ui.html` | API sənədləri |
| `/actuator/health` | Tətbiqin ümumi sağlamlıq vəziyyəti |

Səhifələr Spring Boot tətbiqinin statik fayllarıdır. Ayrı veb interfeys layihəsi yoxdur.

## Əsas iş axınları

### İşçinin hesabını aktivləşdirmək

1. İşçi 1C-də yaradılır. 1C `/api/1c/employee` və ya `/api/1c/employees/batch` vasitəsilə məlumatı ScanIn-ə ötürür. Məsələn, `000000004` kodu ScanIn-də `EMP-004` olur.
2. Hesabını hələ aktivləşdirməmiş işçi üçün ScanIn birdəfəlik kod qaytarır. Kod 7 gün qüvvədədir və istifadə edildikdən sonra silinir.
3. 1C kodu işçiyə təhlükəsiz yolla çatdırır. İşçi giriş səhifəsində işçi kodunu, aktivləşdirmə kodunu, seçdiyi istifadəçi adını və şifrəni daxil edir.
4. Sonrakı girişlərdə istifadəçi adı və şifrə işlədilir. Uğurlu giriş 12 saatlıq JWT verir.

### Ofisə giriş və çıxış

Qapıdakı QR ScanIn-in əsas səhifəsini açır. İşçi daxil olduqdan sonra brauzer `/api/attendance/scan` sorğusu göndərir. Həmin günün ilk uyğun skanı giriş, növbəti skanı çıxış olur. 30 dəqiqə və daha çox gecikmədə səbəb, iş vaxtı bitməmiş çıxışda isə təsdiq və səbəb tələb oluna bilər. Təkrar skanlar yoxlanılır.

Ofis skanında müştərinin IP ünvanı icazəli ofis IP-si ilə uyğun gəlməlidir. Lokal sınaqda `127.0.0.1` istifadə edilə bilər. Hostinqdə proksi varsa, onu düzgün sazlamaq lazımdır; əks halda istifadəçinin IP-si yanlış tanına və skan rədd edilə bilər.

### Səfərdə və kənarda işləmək

İşçi `/field.html` səhifəsində kənar iş girişini və çıxışını qeyd edir. GPS koordinatı, məkan və qeyd əlavə etmək mümkündür. GPS icazəsi verilməsə də sistem kənar iş kimi qeyd apara bilər. Bu axında ofis IP-si yoxlanmır.

### Tapşırıqlar

1C-dən gələn `ASSIGNED` tapşırıq `PENDING` vəziyyətində görünür. İşçi tapşırığı başladır, fasiləyə alır, davam etdirir və tamamlayır. Sistem sərf olunan vaxtı hesablayır; işçi tamamlanma qeydi əlavə edə bilər. Bir işçi eyni anda bir tapşırığı icra edir. İşçi öz iş prosesi daxilində `ADHOC` növündə əlavə fəaliyyət qeydi aça bilər; rəhbərlik tapşırıqlarının əsas mənbəyi 1C-dir.

### HR hesabatı və ixrac

HR tarix üzrə giriş-çıxış, gecikmə, əlavə iş, işlənmiş vaxt və kənar iş məlumatlarını görür. Başlanğıc və son tarix seçərək CSV faylı endirmək mümkündür. Bir ixrac ən çox 366 təqvim gününü əhatə edə bilər. CSV Excel və başqa cədvəl proqramlarında açılır; hazırda `.xlsx` faylı yaradılmır.

İşçilər bölməsində ad, kod, vəzifə, istifadəçi adı və rol üzrə axtarış etmək mümkündür. Siyahı hesabın aktiv/deaktiv və aktivləşmə vəziyyətinə görə süzülə bilər. Bu filtrlər yalnız görünən siyahını dəyişir, məlumatı redaktə etmir.

### Günün avtomatik bağlanması

Planlaşdırıcı hər gün Bakı vaxtı ilə 23:59-da açıq qalmış davamiyyət qeydlərini `FORGOT_CHECKOUT` vəziyyətinə keçirir. HR bunu yoxlamaq üçün əl ilə də başladır. Server sönülü və ya dayanmış olarsa avtomatik bağlanma vaxtında işləməyə bilər.

## 1C inteqrasiyası

1C-nin hər sorğusunda aşağıdakı başlıq olmalıdır:

```http
X-1C-API-Key: <ONE_C_API_KEY dəyəri>
```

`ONE_C_API_KEY` lokal `.env` faylında və ya hostinqin mühit dəyişənlərində saxlanmalıdır. 1C fayl rejimində daimi işləyən agent yoxdursa, ScanIn 1C-yə fasiləsiz qoşula bilməz. Məlumat 1C kodu sorğu göndərəndə yenilənir; daimi WebSocket bağlantısı hazırkı quruluşda yoxdur.

| API | İstiqamət və məqsəd |
| --- | --- |
| `POST /api/1c/employee` | Bir işçini əlavə etmək və ya yeniləmək |
| `POST /api/1c/employees/batch` | İşçi siyahısını ötürmək; cavabda aktivləşdirmə kodları ola bilər |
| `POST /api/1c/task` | Tapşırığı əlavə etmək və ya 1C identifikatoru ilə yeniləmək |
| `GET /api/1c/pull?date=YYYY-MM-DD` | Günün davamiyyətini və tapşırıq nəticələrini götürmək; tarix verilməzsə cari gün seçilir |
| `POST /api/hr/1c/request-employees-sync` | HR sinxronizasiya sorğusu yaradır; 1C sonrakı `pull` cavabındakı `syncEmployeesNeeded` dəyərini yoxlamalıdır |

HR-in sorğusu 1C-ni özü işə salmır. 1C tərəfi sorğunu yoxlamalı və ya məlumatı götürmə əməliyyatını başlamalıdır. Sinxronizasiyanın tezliyi 1C-dəki koda və fayl rejiminin imkanlarına bağlıdır.

## Əsas API-lər

Tam təsviri `/swagger-ui.html` səhifəsində görmək olar. Qorunan sorğular `Authorization: Bearer <JWT>` daşıyır. 1C API-ləri üçün `X-1C-API-Key` də tələb olunur.

| API | Giriş | Məqsəd |
| --- | --- | --- |
| `POST /api/auth/activate` | Açıq | Birdəfəlik kodla işçi hesabını aktivləşdirmək |
| `POST /api/auth/login` | Açıq | İstifadəçi adı və şifrə ilə token almaq |
| `POST /api/attendance/scan` | İşçi tokeni | Ofis davamiyyətini qeyd etmək |
| `POST /api/attendance/field-visit` | İşçi tokeni | Səfər və kənar iş davamiyyətini qeyd etmək |
| `GET /api/tasks/my` | İşçi tokeni | Öz tapşırıqlarını görmək |
| `POST /api/tasks/{id}/start`, `/pause`, `/resume`, `/complete` | İşçi tokeni | Öz tapşırığının vəziyyətini dəyişmək |
| `POST /api/tasks/ad-hoc` | İşçi tokeni | Əlavə fəaliyyət qeydi yaratmaq |
| `GET /api/hr/users` | HR və Admin tokeni | İşçi siyahısını almaq |
| `GET /api/hr/reports/daily?date=YYYY-MM-DD` | HR və Admin tokeni | Günlük hesabatı almaq |
| `GET /api/hr/reports/range?from=YYYY-MM-DD&to=YYYY-MM-DD` | HR və Admin tokeni | Tarix aralığı hesabatını almaq |
| `GET /api/hr/tasks` | HR və Admin tokeni | Tapşırıqların vəziyyətini görmək |
| `POST /api/hr/scheduler/trigger-auto-close` | HR və Admin tokeni | Açıq davamiyyətləri əl ilə bağlamaq |

HR üçün işçi və `ASSIGNED` tapşırıq yaradan API yoxdur; bu məlumatların mənbəyi 1C-dir.

## Texnologiya və quruluş

- Java 21, Spring Boot və Gradle
- PostgreSQL və Flyway verilənlər bazası miqrasiyaları
- JWT əsaslı giriş, BCrypt ilə parol heşləmə
- Bir Spring Boot tətbiqində yerləşən HTML, CSS və JavaScript səhifələri
- OpenAPI/Swagger API təsviri

Əsas kod `src/main/java/com/scanin` qovluğundadır: `controller` sorğuları qəbul edir, `service` qaydaları və hesablamaları icra edir, `dao` məlumatları oxuyub-yazır, `dto` sorğu/cavab quruluşlarını saxlayır, `config` təhlükəsizliyi sazlayır, `scheduler` vaxtlanmış işi başladır.

```text
src/main/java/com/scanin/
  controller/       API sorğularını qəbul edən siniflər
  service/          Biznes qaydaları və hesablamalar
  dao/              Məlumat modelləri və bazaya sorğular
  dto/              API sorğu və cavabları
  config/           Təhlükəsizlik, JWT və ilkin admin sazlamaları
  scheduler/        Gündəlik avtomatik bağlanma işi
src/main/resources/
  static/           index, tasks, field, hr və görünüş faylları
  db/migration/     V1-dən başlayan verilənlər bazası dəyişiklikləri
```

Əsas cədvəllər: `users` işçiləri, rolları, növbə vaxtlarını və aktivləşməni; `attendances` davamiyyət və məkan məlumatlarını; `employee_tasks` tapşırıqları və vaxtları; `office_config` ofis IP-sini və 1C sinxronizasiya sorğusunu saxlayır.

## Lokal işə salma

Java 21 və Docker Desktop, yaxud ayrıca PostgreSQL lazımdır.

1. `.env.example` faylının surətini `.env` adı ilə yaradın.
2. `.env` daxilində verilənlər bazası şifrəsi, uzun təsadüfi `JWT_SECRET`, `ONE_C_API_KEY`, ilkin admin istifadəçi adı və şifrəsini təyin edin. Gizli dəyərləri Git-ə əlavə etməyin.
3. PowerShell-də başladın:

```powershell
Copy-Item .env.example .env
docker compose up --build
```

Tətbiq `http://localhost:8080` ünvanında açılır. PostgreSQL məlumatı `scanin_pgdata` adlı Docker həcmində saxlanır.

Docker istifadə etmədən başlatmaq üçün PostgreSQL-i başladın, `.env` daxilində `DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_USERNAME`, `DB_PASSWORD` dəyərlərini sazlayın və layihənin əsas qovluğunda icra edin:

```powershell
.\gradlew.bat bootRun
```

IntelliJ IDEA-da işə salanda iş qovluğunun layihənin əsas qovluğu olduğunu yoxlayın ki, `.env` tapılsın. İlkin Admin yarandıqdan sonra `INITIAL_ADMIN_USERNAME` və `INITIAL_ADMIN_PASSWORD` dəyərlərini mühitdən silmək olar; hesab verilənlər bazasında qalır.

### Mühit dəyişənləri

| Dəyişən | Məqsəd |
| --- | --- |
| `SERVER_PORT` | Lokal server portu; standart `8080` |
| `DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_USERNAME`, `DB_PASSWORD` | PostgreSQL bağlantısı |
| `JWT_SECRET` | JWT imzalama sirri |
| `ONE_C_API_KEY` | 1C API açarı |
| `OFFICE_IP_IS_STATIC` | `true` olduqda sabit IP istifadə edilir |
| `OFFICE_IP_STATIC_VALUE` | Lokal sınaqda adətən `127.0.0.1` |
| `OFFICE_IP_TRUSTED_PROXIES` | Etibar edilən proksilərin faktiki IP siyahısı |
| `INITIAL_ADMIN_USERNAME` | İlkin admin istifadəçi adı |
| `INITIAL_ADMIN_PASSWORD` | İlkin admin şifrəsi; ən azı 12 simvol |
| `PORT` | Hostinqin verdiyi port; varsa `SERVER_PORT`-u əvəz edir |

## Hostinq, ehtiyat nüsxə və məhdudiyyətlər

Hostinq dəyişənlərini xidmətin idarəetmə panelində sazlayın. Hostinq `PORT` verirsə, tətbiq həmin portdan istifadə edir. Yerləşdirmə təlimatı `DEPLOYMENT.md` faylındadır. Pulsuz sınaq serveri fəaliyyətsizlikdən sonra dayana bilər; ilk sorğu ləngiyə və 23:59 işi ötürülə bilər. Ofis IP yoxlaması üçün proksini faktiki mühitə uyğun sazlamaq lazımdır.

Mövcud sazlama tətbiqin bir nüsxəsi üçün nəzərdə tutulub. Giriş cəhdlərinin məhdudlaşdırıcısı yaddaşda işləyir, planlaşdırıcıda isə bir neçə server arasında ortaq kilid yoxdur. Bir neçə tətbiq nüsxəsi açmazdan əvvəl bu hissələr ortaq saxlancla və paylanmış kilidlə yenidən qurulmalıdır.

`scripts/backup-postgres.ps1` PostgreSQL ehtiyat nüsxəsi yaradır. Nüsxələri tətbiq serverindən ayrı saxlayın və bərpanı sınaq verilənlər bazasında yoxlayın. HTTPS və ehtiyat nüsxə barədə əlavə təlimat `DEPLOYMENT.md` faylındadır.