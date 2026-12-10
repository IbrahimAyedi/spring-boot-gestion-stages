# Modifier un étudiant en CSR

## 1. علاش زدنا التعديل؟

<div dir="rtl" lang="aeb">
كي يتبدّل عنوان البريد الإلكتروني ولا يلزم نصلّح اسم، الـ ADMIN ينجم يبدّل المعلومات من السطر متاع الطالب. في «Ajouter»، الفورمولار يبدأ فارغ وReact يبعث POST باش السيرفر يخلق dossier جديد. في «Modifier»، الفورمولار يبدأ معمّر بالمعلومات الموجودة وReact يبعث PUT على الرابط اللي فيه الـ ID متاع الطالب. الـ dossier يبقى مربوط بنفس الـ ID.
</div>

## 2. Architecture

```text
React → EtudiantsPage → ModifierEtudiantForm / EtudiantForm
      → etudiantApi.js → HTTP PUT /api/etudiants/{id}
      → Spring Security → EtudiantRestController
      → EtudiantService → EtudiantRepository → PostgreSQL
      → HTTP 200 + JSON → React
```

<div dir="rtl" lang="aeb">
كي تضغط «Modifier»، الصفحة تبعث معلومات السطر للفورمولار. وقت تسجّل، الـ service API يطلب CSRF Token من نفس الـ session، وبعد يبعث JSON مع كوكي الـ session والـ header متاع الـ token. Spring Security يتثبّت من دور ADMIN ومن الـ CSRF قبل ما الطلب يوصل للـ controller. الـ controller يتثبّت من البيانات بـ Jakarta Validation ويبعثها للـ service. الـ service يلقى الطالب بالـ ID، يتثبّت من التكرار ويعدّل الداتا عن طريق الـ repository داخل transaction. بعد النجاح يرجع JSON، وReact يبدّل السطر اللي عندو نفس الـ ID.
</div>

## 3. Fichiers

| Emplacement | Rôle et changement |
| --- | --- |
| `frontend/src/components/EtudiantsPage.jsx` | ضفنا زر «Modifier» في كل سطر. الـ state يختار فورمولار واحد. بعد النجاح نبدّل السطر حسب الـ ID ونخلّيو البحث كيف ما هو. |
| `frontend/src/components/EtudiantForm.jsx` | Component جديد مشترك. فيه الحقول والـ validation ورسائلها، ويعطّل الإرسال والإلغاء أثناء الطلب. |
| `frontend/src/components/AjouterEtudiantForm.jsx` | يركّب الفورمولار المشترك بقيم فارغة ويربطو بالـ POST الموجود. |
| `frontend/src/components/ModifierEtudiantForm.jsx` | يعمّر الفورمولار من السطر المختار ويربطو بالـ PUT بالـ ID متاع الطالب. |
| `frontend/src/services/etudiantApi.js` | يجمع طلب الـ CSRF وإرسال JSON في دوال مشتركة. يتثبّت من HTTP 200 ومن الـ ID في الردّ متاع PUT قبل ما يرجّع النتيجة. |
| `frontend/src/App.css` | فيه تصميم زر «Modifier»، شكل الأزرار المعطّلة وتكيّف أزرار الفورمولار مع الشاشة الصغيرة. |
| `src/test/java/tn/iit/gestionstages/config/EtudiantRestControllerTest.java` | كمّلنا تغطية PUT لاختبار البريد الغالط، التكرار والطالب المفقود بـ MockMvc. |
| `docs/CSR_MODIFIER_ETUDIANT_EXPLICATION.md` | الدليل هذا يفسّر المسار ويجمع الاختبارات وأسئلة المناقشة. |

## 4. كيفاش يخدم الكود؟

**React, props et événements**

<div dir="rtl" lang="aeb">
الـ useState يخزّن حالة الصفحة وقيم الحقول. مثلاً، الـ state متاع formulaire يحدّد شنوّة ظاهر. الـ props هي القيم اللي الأب يبعثها للـ component الصغير. هنا الصفحة تبعث etudiant للفورمولار باش يبدأ معمّر. الـ callback هي fonction يبعثها الأب للابن. بعد ردّ ناجح، الفورمولار ينادي onUpdated بالطالب اللي رجّعو السيرفر.
</div>

<div dir="rtl" lang="aeb">
الـ onClick متاع «Modifier» يختار الطالب. الـ onChange يبدّل قيمة الحقل في الـ state متاع الفورمولار. الـ onSubmit يعمل preventDefault باش الصفحة ما تعاودش تتحمّل، وبعد يتثبّت من المدخلات قبل الـ fetch.
</div>

**Validation**

<div dir="rtl" lang="aeb">
الماتريكول string طولها ستّة، والـ regex تسمح كان بالأرقام من 0 لـ 9. مثلاً «001234» تقعد بنفس الأصفار. حقل النصّ يصفّي الكتابة والـ collage ويحدّ الطول. الاسم واللقب والبريد إجباريين. البريد لازم يكون بصيغة صحيحة والفيلير اختيارية. كي تصير غلطة، تظهر الرسالة تحت الحقل. Spring يتثبّت مرّة أخرى حتى كان الطلب جا مباشرة للـ API.
</div>

```js
/^[0-9]{6}$/.test("001234"); // true
/^[0-9]{6}$/.test("1234567"); // false
```

**Requête et erreurs**

<div dir="rtl" lang="aeb">
JSON.stringify يحوّل الـ object لنصّ JSON باش fetch يبعثو. async/await تخلّينا نستناو الـ CSRF وبعدها نتيجة PUT. الـ token مربوط بالـ session ويساعد Spring يتثبّت من مصدر الطلب. وقت الردّ يرجع 400، 403، 404 ولا 409، الفورمولار يبقى محلول ويورّي الرسالة. ردّ HTML، login بعد redirect، ولا انقطاع الشبكة عندهم زادة رسائل. وقت الـ PUT مازال يستنّى، زر التسجيل يتعطّل. بعد 200 وJSON متاع نفس الطالب، الصفحة تعرض رسالة النجاح وتبدّل السطر.
</div>

## 5. مثال ببيانات خيالية

<div dir="rtl" lang="aeb">
الطالب التجريبي ID 41 اسمو Nour Exemple، الماتريكول متاعو «001234»، وكان في «Informatique». نبدّل الفيلير لـ «Data» ونبعث الطلب التالي. الـ ID يتبعث في الرابط، وبقية الحقول في الـ body. بعد الردّ الناجح، السطر في الجدول يوري «Data».
</div>

```http
PUT /api/etudiants/41
Content-Type: application/json
Accept: application/json
```

```json
{
  "matricule": "001234",
  "nom": "Exemple",
  "prenom": "Nour",
  "email": "nour@example.test",
  "filiere": "Data"
}
```

## 6. Tests

| Commande ou vérification | Résultat |
| --- | --- |
| `npm.cmd run lint` dans `frontend` | PASS |
| `npm.cmd run build` dans `frontend` | PASS |
| `mvn.cmd -o "-Dmaven.repo.local=D:/Dev/Outils/Maven/depot_local" "-Dtest=EtudiantRestControllerTest,EtudiantServiceTest,SecurityConfigTest" "-Dspring.jpa.hibernate.ddl-auto=none" "-Ddebug=false" test` | PASS · 54 tests, 0 échec, 0 erreur, 0 ignoré |
| Chrome `--headless --window-size=640,900 --dump-dom` sur le build local avec API simulée | PASS · boutons par ligne, préremplissage, annulation, validation, zéros initiaux, erreurs HTTP et réseau, attente du PUT, mise à jour du tableau, recherche et ajout |
| GET anonyme `http://localhost:8081/api/csrf` avec `curl.exe` | FAIL · port inaccessible lors du contrôle |
| PUT avec une session ADMIN réelle et relecture PostgreSQL | NOT TESTED |

<div dir="rtl" lang="aeb">
MockMvc يجرّب الـ contrôleur والـ Security. اختبارات الـ service تستعمل repositories simulés. في Chrome جرّبنا الواجهة بالـ build المحلي وردود fictives. الـ backend على 8081 ما جاوبش، يعني النسخة اللي تخدم على الـ port ما تنجّمش تتثبت منها في الاختبار هذا. باش نثبتو التسجيل في PostgreSQL في اختبار مراقب، يلزم dossier مخصّص للاختبار وموافقة قبل أي كتابة.
</div>

## 7. Questions de soutenance

1. **Quelle différence entre POST et PUT ?** POST crée un étudiant. PUT modifie la ressource identifiée dans l’URL.
   <div dir="rtl" lang="aeb">في PUT نعرفو شكون الطالب من الـ ID اللي في الرابط.</div>
2. **D’où viennent les valeurs initiales ?** Elles viennent de la ligne sélectionnée et sont passées en props.
   <div dir="rtl" lang="aeb">الجدول عندو الداتا من GET ويبعثها للفورمولار.</div>
3. **Pourquoi garder le matricule comme chaîne ?** Pour préserver les zéros initiaux.
   <div dir="rtl" lang="aeb">كي تكون القيمة «001234»، الزوز أصفار جزء من الماتريكول.</div>
4. **Quel est le rôle de useState ?** Il garde les valeurs de saisie et l’état du formulaire entre deux rendus.
   <div dir="rtl" lang="aeb">كل كتابة تبدّل الـ state وReact يعاود يرسم القيمة.</div>
5. **À quoi sert la validation serveur ?** Elle applique les règles à toute requête reçue par l’API.
   <div dir="rtl" lang="aeb">حتى كان واحد يبعث الطلب من خارج الواجهة، Spring يتثبّت.</div>
6. **Comment Spring protège-t-il PUT ?** Il exige une session ADMIN et un token CSRF valable.
   <div dir="rtl" lang="aeb">الـ rôle يعطي الصلاحية والـ token يحمي الطلب المرتبط بالـ session.</div>
7. **Que signifient 404 et 409 ?** 404 indique une ressource introuvable. 409 signale un conflit, par exemple un email déjà utilisé.
   <div dir="rtl" lang="aeb">في الحالتين الفورمولار يبقى محلول والجدول ما يتبدّلش.</div>
8. **Quand le message de succès apparaît-il ?** Après un HTTP 200 et la lecture du JSON de l’étudiant attendu.
   <div dir="rtl" lang="aeb">React يستنّى تأكيد السيرفر قبل ما يوري النجاح.</div>
9. **Comment la liste est-elle actualisée ?** Un callback remplace l’objet correspondant à l’ID par celui de la réponse.
   <div dir="rtl" lang="aeb">نبدّلو كان السطر المعني والبحث يبقى خدام.</div>
10. **Que démontre MockMvc ?** Il vérifie le contrat HTTP, les validations et les filtres de sécurité avec des services simulés.
    <div dir="rtl" lang="aeb">باش نثبتو الكتابة في PostgreSQL بيدها، يلزم تجربة مراقبة بالداتا التجريبية.</div>
