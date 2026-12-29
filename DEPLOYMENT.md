# ScanIn şirkət daxili quraşdırması

ScanIn təxminən 50 işçili bir şirkət üçün nəzərdə tutulub və bu konfiqurasiya bir tətbiq instansiyası ilə işləyir. Render `PORT` dəyişənini verdiyinə görə tətbiq həmin portu avtomatik istifadə edir; lokal Docker quraşdırmasında `SERVER_PORT` işləyir.

## İlk quraşdırma

1. `.env.example` faylını `.env` kimi köçürün və bütün `replace_...` dəyərləri unikal sirlərlə əvəz edin. Məsələn, `JWT_SECRET` və `ONE_C_API_KEY` üçün ən azı 32 baytlıq təsadüfi dəyər yaradın.
2. İlk açılışda `INITIAL_ADMIN_USERNAME` və `INITIAL_ADMIN_PASSWORD` təyin edin. Parol ən azı 12 simvol olmalıdır. Admin bazada yarandıqdan sonra bu iki dəyişəni `.env`-dən silin.
3. `docker compose up --build -d` ilə başladın. Tətbiq sağlamlıq yoxlamasını `/actuator/health` ünvanından verir. PostgreSQL portu və tətbiq portu yalnız serverin localhost interfeysində açılır.
4. Serverin qarşısında HTTPS reverse proxy qurun və brauzer/1C trafikini HTTPS ilə ötürün. `OFFICE_IP_TRUSTED_PROXIES`-ə yalnız proxy serverinin ScanIn-dən görünən IP ünvanını yazın. Proxy gələn `X-Forwarded-For` dəyərini özü müşahidə etdiyi client IP ilə əvəz etməlidir. Boş saxlanarsa bu başlığa etibar edilmir.

## 1C inteqrasiyası və işçi aktivləşdirməsi

1C sorğularının hər birində `X-1C-API-Key: <ONE_C_API_KEY>` başlığı olmalıdır. API açarı yoxdursa və ya yanlışdırsa `/api/1c/**` sorğuları rədd edilir. Aktivləşdirmə kodu 7 gün qüvvədədir və ilk istifadədən sonra silinir.

1C işçi sinxronizasiyasının cavabında hələ aktivləşdirilməmiş işçilər üçün `activationCodes` siyahısı gəlir. Hər işçiyə uyğun birdəfəlik kodu təhlükəsiz kanalla çatdırın. İşçi ScanIn giriş səhifəsində işçi kodu, birdəfəlik kod, istifadəçi adı və parolu daxil edir. Aktivləşmədən sonra birdəfəlik kod silinir.

HR panelində işçi və tapşırıq yaratmaq yoxdur. İşçi və ASSIGNED tapşırıqlar 1C-də yaradılıb uyğun olaraq `/api/1c/employees/batch` və `/api/1c/task` vasitəsilə ötürülür. HR paneli sinxronizasiya sorğusu göndərə, hesabatlara və tapşırıq monitorinqinə baxa bilər.

1C işçi DTO-sunda `active` sahəsi göndərilərsə hesab aktiv/deaktiv edilir. Deaktiv işçi login və API sorğuları edə bilmir; davamiyyət və tapşırıq tarixçəsi saxlanılır.

## Ehtiyat nüsxə

Windows PowerShell-də layihə qovluğundan `./scripts/backup-postgres.ps1` işlədin. Fayl `backups/` qovluğunda custom-format PostgreSQL dump kimi yaranır və Git-ə daxil edilmir. Faylları ayrıca qorunan serverə və ya backup xidmətinə köçürün.

Restore zamanı əvvəlki dump faylını konteynerə köçürüb `pg_restore --clean --if-exists` ilə bərpa edin. Bərpanı əsas bazada etməzdən əvvəl ayrıca test bazasında yoxlayın.

## Əməliyyat sərhədləri

- `ONE_C_API_KEY`, `JWT_SECRET`, DB parolu və ilkin admin parolunu repoya commit etməyin.
- Bazanı və tətbiqi ictimai şəbəkəyə birbaşa açmayın; HTTPS reverse proxy-dən istifadə edin.
- Tətbiq hazırda bir instansiya üçün sazlanıb. Birdən çox instansiyaya keçməzdən əvvəl autentifikasiya rate limitini paylanmış storage-a keçirin və scheduler üçün distributed lock əlavə edin.
