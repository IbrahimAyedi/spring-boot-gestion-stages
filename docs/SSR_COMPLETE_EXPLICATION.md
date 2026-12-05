# بوابة متابعة التربص — شرح تقني للـ SSR

<div dir="rtl">

## 1. شنوّة تعمل البوابة؟

التطبيق يخدم بطريقة **Server-Side Rendering (SSR)**: المتصفّح يبعث request، Spring MVC يعالجها، وبعد Thymeleaf يركّب HTML في السيرفر ويرجّعو للمستخدم. ما فماش واجهة JavaScript منفصلة ولا API للـ portal.

الطالب يدخل من `/dashboard` ويمشي لـ `/mon-stage`. القائمة توري كان التربّصات المربوطة بحساب الطالب الحالي. من تفاصيل التربّص ينجم يتفرّج على مراحل التقدّم والـ livrables، وينجم يبعث **معلومات livrable ورابط اختياري**. التطبيق ما يرفعش ملفات وما يبدّلش التربّصات.

## 2. مسار الهوية والحماية

1. Spring Security يتحقّق من تسجيل الدخول ويعطي المستخدم role من قاعدة البيانات.
2. الـ controller ياخو الاسم من `Authentication.getName()`؛ ما يستقبلش `etudiantId` من URL ولا من form.
3. `EspaceEtudiantService` يلقى `Utilisateur` بالـ username في `UtilisateurRepository`.
4. الخدمة ترفض الحساب إذا موش active، موش `ETUDIANT`، ما عندوش `Etudiant` مربوط، أو الـ ID ناقص.
5. تفاصيل تربّص معيّن تتجاب باستعلام مربوط بالزوز: `stageId` و`etudiantId` المستخرج من الحساب.
6. كان التربّص موش تابع للطالب، يصير رفض HTTP 403 قبل ما تتقرا المراحل ولا الـ livrables.
7. وقت الإيداع، نفس التثبّت يصير قبل ما `LivrableService` يعمل أي حفظ.

قواعد `/mon-stage` محددة حسب HTTP method والـ role في `SecurityConfig`. CSRF مازال مفعّل؛ POST يلزمو token صالح. إخفاء زرّ في HTML وحدو موش حماية: السيرفر هو اللي يقرّر الصلاحية.

## 3. إيداع livrable: شنوّة يتخزّن؟

الموديل الحالي `Livrable` فيه عنوان، وصف، رابط، تاريخ إيداع، ومرجع للتربّص. ما فيهش عمود لملف مرفوع، ولا حالة موافقة، ولا ربط بمرحلة `EtapeStage`. لذلك الواجهة الحالية تحفظ metadata ورابط HTTP/HTTPS فقط، والتاريخ يتسجّل آلياً. ما نزيدوش status ولا upload من غير requirement وتغيير schema منفصل.

التحقّقات تشمل عنوان مطلوب وطولو الأقصى 255، وصف أقصاه 2000، رابط أقصاه 1000، وضرورة وجود وصف أو رابط. الرابط، كان موجود، لازم يكون HTTP أو HTTPS صالح. الـ form يرجّع أخطاء التحقّق للمستخدم وما يعملش redirect نجاح وقت الفشل.

## 4. مصفوفة الوظائف

| الوظيفة | المسار | المصدر والحماية |
|---|---|---|
| Dashboard حسب الدور | `GET /dashboard` | `DashboardController` يمرّر flags حسب role؛ الإحصائيات تتجاب كان للـ ADMIN. |
| قائمة تربّصات الطالب | `GET /mon-stage` | `EspaceEtudiantMvcController` يستعمل username المصادق عليه؛ الخدمة ترجع تربّصات `etudiant_id` متاعو. |
| تفاصيل تربّص | `GET /mon-stage/{stageId}` | `chercherStageAccessible` يعمل query بالـ stage والطالب قبل استدعاء خدمات المراحل والـ livrables. |
| فتح form إيداع | `GET /mon-stage/{stageId}/livrables/nouveau` | يتثبت من الملكية قبل عرض الفورم. |
| إيداع metadata | `POST /mon-stage/{stageId}/livrables` | role طالب + CSRF + validation + تثبّت ملكية قبل الحفظ. |
| متابعة المراحل | داخل صفحة تفاصيل التربّص | قراءة فقط، وبعد نجاح ownership check. |
| عرض livrables | داخل صفحة تفاصيل التربّص | قراءة فقط، وبعد نجاح ownership check؛ الرابط الآمن فقط يتعرض كرابط. |
| إدارة ADMIN | مسارات CRUD الموجودة | تبقى تحت قواعد ADMIN الموجودة؛ إضافة بوابة الطالب ما تعطيش صلاحيات إدارية. |
| بوابة الأستاذ | `/mes-stages` | تبقى منفصلة ومحمية بـ `ROLE_ENSEIGNANT`. |
| رفع ملف / موافقة على livrable | غير موجود | ما فماش رفع ملفات ولا workflow موافقة في الموديل الحالي. |

## 5. ملفات أساسية

- `src/main/java/tn/iit/gestionstages/config/SecurityConfig.java` — قواعد الأدوار والـ routes وCSRF.
- `src/main/java/tn/iit/gestionstages/controller/mvc/EspaceEtudiantMvcController.java` — صفحات القائمة والتفاصيل والفورم والـ POST.
- `src/main/java/tn/iit/gestionstages/service/EspaceEtudiantService.java` — استخراج الطالب من الحساب والتحقق من ملكية stage قبل القراءة/الحفظ.
- `src/main/java/tn/iit/gestionstages/service/LivrableService.java` — validation، ربط الـ livrable بالـ stage، وتسجيل التاريخ.
- `src/main/java/tn/iit/gestionstages/controller/mvc/form/LivrableForm.java` — validation متاع form.
- `src/main/java/tn/iit/gestionstages/entity/Livrable.java` — شكل بيانات livrable الموجود.
- `src/main/java/tn/iit/gestionstages/controller/mvc/DashboardController.java` و`src/main/resources/templates/dashboard/index.html` — واجهة حسب role.
- `src/main/resources/templates/etudiant/` — واجهات الطالب: القائمة، التفاصيل، وفورم الإيداع.
- `src/test/java/tn/iit/gestionstages/config/EspaceEtudiantSecurityTest.java` — اختبارات MVC والصلاحيات وCSRF والـ HTML.
- `src/test/java/tn/iit/gestionstages/service/EspaceEtudiantServiceTest.java` — اختبار أن الملكية تتثبت قبل خدمة الحفظ.

## 6. أسئلة وأجوبة للمناقشة الشفوية

### 1. شنوة معناها SSR؟
السيرفر هو اللي يركّب HTML باستعمال Thymeleaf ويرجّعو للمتصفح. هذا المشروع ما يستحقش frontend منفصل باش يعرض صفحات الطالب.

### 2. علاش ما ناخذوش `etudiantId` من الفورم؟
خاطر المستخدم ينجم يبدّل قيمة من المتصفح. ناخذو username من `Authentication` ونستخرجو الـ ID من قاعدة البيانات.

### 3. كيفاش نعرفو اللي الحساب مربوط بطالب؟
`EspaceEtudiantService` يلقى `Utilisateur` بالـ username ويتثبت من role والحالة والـ relation مع `Etudiant`.

### 4. شنوّة يصير لحساب طالب موش active؟
الخدمة ترفض العملية بـ `AccessDeniedException`؛ ما ترجعش قائمة ولا تفاصيل.

### 5. كيفاش تمنع طالب يشوف تربّص طالب آخر؟
الاستعلام يستعمل `findByIdAndEtudiant_Id(stageId, authenticatedStudentId)`. إذا ما يلقى حتى نتيجة، يصير 403.

### 6. علاش نعملو ownership check قبل ما نجيبو الـ livrables؟
باش ما يصير حتى تحميل لمعلومات مرتبطة بتربّص موش ملك المستخدم. الكنترولر يثبت الملكية قبل ما ينادي خدمات المراحل والـ livrables.

### 7. هل رقم stage في URL يكفي باش يثبت الملكية؟
لا. هو identifier فقط. السيرفر يقارنو بمالك التربّص المستخرج من الحساب.

### 8. شكون يدخل لـ `/mon-stage`؟
كان المستخدم المصادق بدور `ETUDIANT`. الـ anonymous يتحوّل للـ login، والأدوار الأخرى تتمنع.

### 9. علاش نختبرو الصلاحيات في السيرفر موش كان نخبيو الأزرار؟
الـ HTML ينجم المستخدم يبدلو أو يبعث request مباشرة. قرار السماح لازم يصير في Spring Security والخدمات.

### 10. شنوة CSRF؟
حماية ضد requests مزوّرة تستغل session المستخدم. POST متاع الإيداع ما يتقبلش من غير token صالح.

### 11. هل الإيداع يرفع PDF ولا Word؟
لا. الواجهة الحالية تسجّل عنوان ووصف أو رابط. ما تعملش upload وما فماش حقل file.

### 12. علاش الرابط محدود لـ HTTP وHTTPS؟
باش ما نقبلوش schemes خطرة كيما `javascript:`. التثبت موجود في منطق الخدمة، موش كان في نوع input بالمتصفح.

### 13. هل الوصف مطلوب ديما؟
العنوان مطلوب، وزادة لازم يكون فما وصف أو رابط على الأقل. ينجم الوصف يكون فارغ كان الرابط موجود والعكس.

### 14. شكون يحدد تاريخ الإيداع؟
الخدمة تسجّل التاريخ وقت الإيداع؛ المستخدم ما يتحكّمش فيه من الفورم.

### 15. هل فما موافقة من الأستاذ على الـ livrable؟
الموديل الحالي ما فيهش حقل حالة أو موافقة. ما نعرضوش workflow موش موجود في قاعدة البيانات.

### 16. كيفاش يتعامل التطبيق مع طالب ما عندوش stage؟
يعرض empty state واضحة بدل جدول فارغ أو exception، وما ينشئش ولا يربط تربّص وحدو.

### 17. هل الطالب ينجم يعدّل أو يمسح livrable؟
ما فماش أزرار تعديل أو حذف في واجهة الطالب. عمليات ADMIN الموجودة تبقى منفصلة وتحت صلاحياتها.

### 18. كيفاش نثبتو أن الملكية تسبق الحفظ؟
اختبار الخدمة يتحقق من ترتيب النداءات: البحث على المستخدم، query الملكية، وبعدها فقط `LivrableService.ajouterLivrable`. واختبار stage أجنبي يتأكد أن خدمة الحفظ ما تتنادىش.

### 19. هل الاختبارات تثبت بيانات PostgreSQL الحقيقية؟
اختبارات Mockito وMockMvc تثبت سلوك الكود والـ HTTP rules مع mocks. التحقق من ربط الحسابات والتربّصات الحقيقية يتعمل باستعلامات read-only منفصلة.

### 20. شنوّة يلزم قبل إضافة رفع الملفات؟
Requirement مستقل، تحديد التخزين والصلاحيات والحجم والأنواع والفحص والتنظيف، schema أو storage مناسب، واختبارات أمنية. ما نخلطوش هذا التغيير مع metadata الحالي.

</div>
