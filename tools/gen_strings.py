#!/usr/bin/env python3
"""توليد Strings.java بـ32 لغة. عدّل هنا ثم أعد التشغيل."""
import json, os

KEYS = ["app_name","hint","flash","gallery","manual","settings","call","whatsapp",
"copy","scan_again","copied","invalid","no_whatsapp","cam_needed","grant","choose",
"found","wa_label","wa_preview","unpaid_toggle","direct_call","direct_call_desc",
"language","back","ok","cancel","manual_title","manual_hint","no_number",
"searching","default_wa","unpaid_marker","ocr_failed","camera_failed","crash_title",
"crash_hint","copy_report","share","close","reading_image","no_number_hint",
"image_read_failed","diag_toggle","test_ocr","diag_frames",
"last_ocr","ocr_error","wa_choose","wa_default","wa_ask_every_time",
"wa_open_failed","about","made_by","telegram","github","link_copied",
"link_open_failed","compare_invoice","uncertain_digit",
"tap_digit_fix","show_number_image","open_mode","open_restore",
"open_new_scan","clear_last","last_cleared",
"history","history_search","history_empty","shown_only","copied_badge",
"source_camera","source_gallery","source_manual","delete_entry",
"delete_entry_confirm","clear_history","clear_history_confirm",
"history_cleared","export_history","entry_deleted",
"check_updates","checking_updates","up_to_date","update_check_failed",
"update_available","new_version","download_update","later",
"update_mandatory_note","export_data","import_data","data_desc",
"export_done","export_failed","import_confirm","import_done","import_failed"]

# default_wa: 5 أسطر بنفس البنية والإيموجي؛ unpaid_marker = السطر الرابع
WA = {
"ar":"السلام عليكم ورحمة الله وبركاته 🖐️\nمعاكم مندوب بيتوتي 🚗📦\nممكن ترسل لي الموقع📍؟ أول ما أصل أبلغك بإذن الله 📲\nوفي حالة كان الطلب غير مدفوع:\nحاب تدفع (كاش 💵 أو شبكة 💳)؟",
"en":"Hello, peace be upon you 🖐️\nThis is your Baytoti delivery driver 🚗📦\nCould you send me your location📍? I'll let you know as soon as I arrive 📲\nAnd if the order is unpaid:\nWould you like to pay (cash 💵 or card 💳)?",
"ru":"Здравствуйте 🖐️\nЭто курьер Baytoti 🚗📦\nПришлите, пожалуйста, вашу локацию📍? Сообщу, как только приеду 📲\nА если заказ не оплачен:\nОплатите (наличными 💵 или картой 💳)?",
"uk":"Вітаю 🖐️\nЦе кур'єр Baytoti 🚗📦\nНадішліть, будь ласка, вашу локацію📍? Повідомлю, щойно приїду 📲\nА якщо замовлення не оплачене:\nОплатите (готівкою 💵 чи карткою 💳)?",
"de":"Hallo 🖐️\nHier ist Ihr Baytoti-Lieferfahrer 🚗📦\nKönnen Sie mir Ihren Standort senden📍? Ich melde mich, sobald ich da bin 📲\nUnd falls die Bestellung unbezahlt ist:\nMöchten Sie (bar 💵 oder mit Karte 💳) zahlen?",
"fr":"Bonjour 🖐️\nC'est votre livreur Baytoti 🚗📦\nPouvez-vous m'envoyer votre position📍 ? Je vous préviendrai dès mon arrivée 📲\nEt si la commande n'est pas payée :\nSouhaitez-vous payer (en espèces 💵 ou par carte 💳) ?",
"es":"Hola 🖐️\nSoy tu repartidor de Baytoti 🚗📦\n¿Puedes enviarme tu ubicación📍? Te avisaré en cuanto llegue 📲\nY si el pedido no está pagado:\n¿Quieres pagar (en efectivo 💵 o con tarjeta 💳)?",
"it":"Ciao 🖐️\nSono il corriere Baytoti 🚗📦\nPuoi inviarmi la tua posizione📍? Ti avviso appena arrivo 📲\nE se l'ordine non è pagato:\nVuoi pagare (in contanti 💵 o con carta 💳)?",
"pt":"Olá 🖐️\nSou o entregador da Baytoti 🚗📦\nPode enviar-me a sua localização📍? Aviso assim que chegar 📲\nE se o pedido não estiver pago:\nQuer pagar (em dinheiro 💵 ou cartão 💳)?",
"tr":"Merhaba 🖐️\nBaytoti teslimat sürücünüzüm 🚗📦\nKonumunuzu gönderebilir misiniz📍? Varır varmaz haber vereceğim 📲\nSipariş ödenmemişse:\n(nakit 💵 veya kartla 💳) ödemek ister misiniz?",
"fa":"سلام 🖐️\nپیک تحویل Baytoti هستم 🚗📦\nممکنه موقعیتتون رو بفرستید📍؟ به محض رسیدن خبرتون می‌کنم 📲\nو اگر سفارش پرداخت نشده:\nمی‌خواهید (نقدی 💵 یا با کارت 💳) پرداخت کنید؟",
"ur":"السلام علیکم 🖐️\nمیں Baytoti کا ڈیلیوری ڈرائیور ہوں 🚗📦\nکیا آپ اپنی لوکیشن بھیج سکتے ہیں📍؟ پہنچتے ہی اطلاع دوں گا 📲\nاور اگر آرڈر کی ادائیگی نہیں ہوئی:\nکیا آپ (نقد 💵 یا کارڈ 💳) سے ادائیگی کرنا چاہیں گے؟",
"id":"Halo 🖐️\nSaya kurir pengiriman Baytoti 🚗📦\nBisakah Anda mengirim lokasi Anda📍? Saya kabari begitu sampai 📲\nDan jika pesanan belum dibayar:\nMau bayar (tunai 💵 atau kartu 💳)?",
"ms":"Hai 🖐️\nSaya penghantar Baytoti 🚗📦\nBoleh hantar lokasi anda📍? Saya maklumkan sebaik tiba 📲\nDan jika pesanan belum dibayar:\nNak bayar (tunai 💵 atau kad 💳)?",
"hi":"नमस्ते 🖐️\nमैं Baytoti डिलीवरी ड्राइवर हूँ 🚗📦\nक्या आप अपना स्थान भेज सकते हैं📍? पहुँचते ही बता दूँगा 📲\nऔर अगर ऑर्डर का भुगतान नहीं हुआ है:\nक्या आप (नकद 💵 या कार्ड 💳) से भुगतान करना चाहेंगे?",
"bn":"আসসালামু আলাইকুম 🖐️\nআমি Baytoti ডেলিভারি ড্রাইভার 🚗📦\nআপনার অবস্থান পাঠাতে পারবেন📍? পৌঁছালেই জানাবো 📲\nআর অর্ডারটি পরিশোধ না হয়ে থাকলে:\n(নগদ 💵 নাকি কার্ড 💳) দিয়ে পরিশোধ করতে চান?",
"zh-CN":"您好 🖐️\n我是 Baytoti 配送员 🚗📦\n能把您的位置发给我吗📍？我一到就通知您 📲\n如果订单尚未付款：\n您想用（现金 💵 还是刷卡 💳）付款？",
"ja":"こんにちは 🖐️\nBaytotiの配達員です 🚗📦\n位置情報を送っていただけますか📍？到着したらすぐお知らせします 📲\n注文が未払いの場合：\n（現金 💵 かカード 💳）どちらでお支払いですか？",
"ko":"안녕하세요 🖐️\nBaytoti 배달 기사입니다 🚗📦\n위치를 보내주실 수 있나요📍? 도착하면 바로 알려드리겠습니다 📲\n주문이 미결제인 경우:\n(현금 💵 또는 카드 💳) 중 무엇으로 결제하시겠어요?",
"pl":"Dzień dobry 🖐️\nTu kurier Baytoti 🚗📦\nCzy może Pan/Pani wysłać lokalizację📍? Dam znać, gdy tylko dotrę 📲\nA jeśli zamówienie jest nieopłacone:\nZapłaci Pan/Pani (gotówką 💵 czy kartą 💳)?",
"nl":"Hallo 🖐️\nIk ben uw Baytoti-bezorger 🚗📦\nKunt u uw locatie sturen📍? Ik laat het weten zodra ik er ben 📲\nEn als de bestelling onbetaald is:\nWilt u (contant 💵 of met kaart 💳) betalen?",
"sv":"Hej 🖐️\nDet är din Baytoti-bud 🚗📦\nKan du skicka din plats📍? Jag meddelar så fort jag är framme 📲\nOch om beställningen är obetald:\nVill du betala (kontant 💵 eller med kort 💳)?",
"no":"Hei 🖐️\nDet er Baytoti-budet ditt 🚗📦\nKan du sende posisjonen din📍? Jeg sier ifra så snart jeg er fremme 📲\nOg hvis bestillingen er ubetalt:\nVil du betale (kontant 💵 eller med kort 💳)?",
"da":"Hej 🖐️\nDet er din Baytoti-bud 🚗📦\nKan du sende din placering📍? Jeg giver besked, så snart jeg er fremme 📲\nOg hvis ordren er ubetalt:\nVil du betale (kontant 💵 eller med kort 💳)?",
"fi":"Hei 🖐️\nOlen Baytoti-kuljettajasi 🚗📦\nVoitko lähettää sijaintisi📍? Ilmoitan heti kun saavun 📲\nJa jos tilaus on maksamatta:\nHaluatko maksaa (käteisellä 💵 vai kortilla 💳)?",
"el":"Γεια σας 🖐️\nΕίμαι ο διανομέας της Baytoti 🚗📦\nΜπορείτε να μου στείλετε την τοποθεσία σας📍; Θα σας ειδοποιήσω μόλις φτάσω 📲\nΚαι αν η παραγγελία είναι απλήρωτη:\nΘέλετε να πληρώσετε (μετρητά 💵 ή με κάρτα 💳);",
"he":"שלום 🖐️\nאני שליח Baytoti 🚗📦\nאפשר לשלוח לי את המיקום📍? אודיע לך ברגע שאגיע 📲\nואם ההזמנה לא שולמה:\nתרצה לשלם (במזומן 💵 או בכרטיס 💳)?",
"th":"สวัสดีครับ 🖐️\nผมเป็นคนส่งของ Baytoti 🚗📦\nส่งตำแหน่งของคุณให้หน่อยได้ไหม📍? ถึงแล้วจะแจ้งทันที 📲\nและหากออเดอร์ยังไม่ได้ชำระ:\nต้องการจ่าย (เงินสด 💵 หรือบัตร 💳) ครับ?",
"vi":"Xin chào 🖐️\nTôi là tài xế giao hàng Baytoti 🚗📦\nBạn gửi vị trí cho tôi được không📍? Tôi sẽ báo ngay khi đến 📲\nVà nếu đơn hàng chưa thanh toán:\nBạn muốn trả (tiền mặt 💵 hay thẻ 💳)?",
"cs":"Dobrý den 🖐️\nJsem váš kurýr Baytoti 🚗📦\nMůžete mi poslat svou polohu📍? Dám vědět, jakmile dorazím 📲\nA pokud objednávka není zaplacená:\nChcete platit (hotově 💵 nebo kartou 💳)?",
"ro":"Bună ziua 🖐️\nSunt curierul Baytoti 🚗📦\nÎmi puteți trimite locația📍? Vă anunț imediat ce ajung 📲\nȘi dacă comanda este neplătită:\nDoriți să plătiți (numerar 💵 sau card 💳)?",
"hu":"Üdvözlöm 🖐️\nA Baytoti futárja vagyok 🚗📦\nElküldené a tartózkodási helyét📍? Szólok, amint megérkezem 📲\nÉs ha a rendelés nincs kifizetve:\n(készpénzzel 💵 vagy kártyával 💳) szeretne fizetni?",
}

# بقية النصوص بترتيب KEYS دون الأخيرين
T = {
"ar":["ماسح رقم جوال الفاتورة", "وجّه الكاميرا لأعلى الفاتورة عند سطر «العميل»", "الكشاف", "من المعرض", "إدخال يدوي", "الإعدادات", "اتصال", "واتساب", "نسخ", "مسح جديد", "تم نسخ الرقم", "الرقم غير صالح، صحّحه ثم حاول", "واتساب غير مثبّت على الجهاز", "يحتاج البرنامج إذن الكاميرا للمسح", "منح إذن الكاميرا", "اختر الرقم الصحيح", "رقم العميل", "جملة الواتساب الجاهزة", "معاينة الرسالة", "الطلب غير مدفوع", "اتصال مباشر", "يتصل فورًا بدل فتح لوحة الاتصال (يطلب إذن الاتصال)", "اللغة", "رجوع", "موافق", "إلغاء", "إدخال رقم يدويًا", "05xxxxxxxx", "لم يُعثر على رقم جوال في الصورة", "جارٍ البحث عن الرقم…"],
"en":["Invoice Phone Scanner", "Point the camera at the top of the invoice, at the customer line", "Flash", "From gallery", "Manual entry", "Settings", "Call", "WhatsApp", "Copy", "New scan", "Number copied", "Invalid number, fix it and try again", "WhatsApp is not installed", "The app needs camera permission to scan", "Grant camera permission", "Choose the correct number", "Customer number", "Ready WhatsApp message", "Message preview", "Order is unpaid", "Direct call", "Calls immediately instead of opening the dialer (asks for call permission)", "Language", "Back", "OK", "Cancel", "Enter number manually", "05xxxxxxxx", "No mobile number found in the image", "Looking for the number…"],
"ru":["Сканер номера с чека", "Наведите камеру на верх чека, на строку клиента", "Фонарь", "Из галереи", "Ввести вручную", "Настройки", "Позвонить", "WhatsApp", "Копировать", "Новое сканирование", "Номер скопирован", "Неверный номер, исправьте и повторите", "WhatsApp не установлен", "Приложению нужно разрешение камеры", "Разрешить камеру", "Выберите верный номер", "Номер клиента", "Готовое сообщение WhatsApp", "Предпросмотр сообщения", "Заказ не оплачен", "Прямой звонок", "Звонит сразу вместо открытия набора (запросит разрешение)", "Язык", "Назад", "ОК", "Отмена", "Ввести номер вручную", "05xxxxxxxx", "Номер не найден на изображении", "Ищу номер…"],
"uk":["Сканер номера з чека", "Наведіть камеру на верх чека, на рядок клієнта", "Ліхтар", "З галереї", "Ввести вручну", "Налаштування", "Зателефонувати", "WhatsApp", "Копіювати", "Нове сканування", "Номер скопійовано", "Невірний номер, виправте і повторіть", "WhatsApp не встановлено", "Застосунку потрібен дозвіл камери", "Дозволити камеру", "Виберіть правильний номер", "Номер клієнта", "Готове повідомлення WhatsApp", "Попередній перегляд", "Замовлення не оплачене", "Прямий дзвінок", "Телефонує одразу замість набору (запитає дозвіл)", "Мова", "Назад", "ОК", "Скасувати", "Ввести номер вручну", "05xxxxxxxx", "Номер не знайдено на зображенні", "Шукаю номер…"],
"de":["Rechnungs-Nummernscanner", "Kamera auf den oberen Teil der Rechnung richten, zur Kundenzeile", "Blitz", "Aus Galerie", "Manuell eingeben", "Einstellungen", "Anrufen", "WhatsApp", "Kopieren", "Neuer Scan", "Nummer kopiert", "Ungültige Nummer, bitte korrigieren", "WhatsApp ist nicht installiert", "Die App braucht die Kameraerlaubnis", "Kamera erlauben", "Richtige Nummer wählen", "Kundennummer", "Fertige WhatsApp-Nachricht", "Nachrichtenvorschau", "Bestellung ist unbezahlt", "Direktanruf", "Ruft sofort an statt Wähltastatur (fragt Erlaubnis)", "Sprache", "Zurück", "OK", "Abbrechen", "Nummer manuell eingeben", "05xxxxxxxx", "Keine Mobilnummer im Bild gefunden", "Suche Nummer…"],
"fr":["Scanner de numéro de facture", "Visez le haut de la facture, à la ligne du client", "Flash", "Depuis la galerie", "Saisie manuelle", "Réglages", "Appeler", "WhatsApp", "Copier", "Nouveau scan", "Numéro copié", "Numéro invalide, corrigez-le", "WhatsApp n'est pas installé", "L'application a besoin de la caméra", "Autoriser la caméra", "Choisissez le bon numéro", "Numéro du client", "Message WhatsApp prêt", "Aperçu du message", "Commande non payée", "Appel direct", "Appelle immédiatement au lieu du composeur (demande l'autorisation)", "Langue", "Retour", "OK", "Annuler", "Saisir le numéro manuellement", "05xxxxxxxx", "Aucun numéro trouvé dans l'image", "Recherche du numéro…"],
"es":["Escáner de número de factura", "Apunta la cámara a la parte superior de la factura, a la línea del cliente", "Linterna", "Desde la galería", "Entrada manual", "Ajustes", "Llamar", "WhatsApp", "Copiar", "Nuevo escaneo", "Número copiado", "Número no válido, corrígelo", "WhatsApp no está instalado", "La app necesita permiso de cámara", "Permitir cámara", "Elige el número correcto", "Número del cliente", "Mensaje de WhatsApp listo", "Vista previa del mensaje", "Pedido no pagado", "Llamada directa", "Llama al instante en vez de abrir el marcador (pide permiso)", "Idioma", "Atrás", "Aceptar", "Cancelar", "Introducir número manualmente", "05xxxxxxxx", "No se encontró ningún número en la imagen", "Buscando el número…"],
"it":["Scanner numero fattura", "Punta la fotocamera in alto sulla fattura, alla riga del cliente", "Torcia", "Dalla galleria", "Inserimento manuale", "Impostazioni", "Chiama", "WhatsApp", "Copia", "Nuova scansione", "Numero copiato", "Numero non valido, correggilo", "WhatsApp non è installato", "L'app richiede il permesso fotocamera", "Consenti fotocamera", "Scegli il numero giusto", "Numero del cliente", "Messaggio WhatsApp pronto", "Anteprima messaggio", "Ordine non pagato", "Chiamata diretta", "Chiama subito invece di aprire il tastierino (chiede il permesso)", "Lingua", "Indietro", "OK", "Annulla", "Inserisci numero manualmente", "05xxxxxxxx", "Nessun numero trovato nell'immagine", "Cerco il numero…"],
"pt":["Scanner de número da fatura", "Aponte a câmara para o topo da fatura, na linha do cliente", "Lanterna", "Da galeria", "Introdução manual", "Definições", "Ligar", "WhatsApp", "Copiar", "Nova leitura", "Número copiado", "Número inválido, corrija-o", "O WhatsApp não está instalado", "A app precisa de permissão da câmara", "Permitir câmara", "Escolha o número certo", "Número do cliente", "Mensagem WhatsApp pronta", "Pré-visualização", "Pedido não pago", "Chamada direta", "Liga de imediato em vez de abrir o marcador (pede permissão)", "Idioma", "Voltar", "OK", "Cancelar", "Introduzir número manualmente", "05xxxxxxxx", "Nenhum número encontrado na imagem", "A procurar o número…"],
"tr":["Fatura Numara Tarayıcı", "Kamerayı faturanın üstüne, müşteri satırına doğrultun", "Fener", "Galeriden", "Elle gir", "Ayarlar", "Ara", "WhatsApp", "Kopyala", "Yeni tarama", "Numara kopyalandı", "Geçersiz numara, düzeltin", "WhatsApp yüklü değil", "Uygulamanın kamera iznine ihtiyacı var", "Kameraya izin ver", "Doğru numarayı seçin", "Müşteri numarası", "Hazır WhatsApp mesajı", "Mesaj önizlemesi", "Sipariş ödenmemiş", "Doğrudan arama", "Çevirici yerine hemen arar (izin ister)", "Dil", "Geri", "Tamam", "İptal", "Numarayı elle gir", "05xxxxxxxx", "Görüntüde numara bulunamadı", "Numara aranıyor…"],
"fa":["اسکنر شماره فاکتور", "دوربین را به بالای فاکتور، سطر مشتری بگیرید", "چراغ‌قوه", "از گالری", "ورود دستی", "تنظیمات", "تماس", "واتساپ", "کپی", "اسکن جدید", "شماره کپی شد", "شماره نامعتبر است، اصلاح کنید", "واتساپ نصب نیست", "برنامه به مجوز دوربین نیاز دارد", "اجازه دوربین", "شماره درست را انتخاب کنید", "شماره مشتری", "پیام آماده واتساپ", "پیش‌نمایش پیام", "سفارش پرداخت نشده", "تماس مستقیم", "به‌جای صفحه شماره‌گیری فوراً تماس می‌گیرد (مجوز می‌خواهد)", "زبان", "بازگشت", "تأیید", "لغو", "ورود دستی شماره", "05xxxxxxxx", "شماره‌ای در تصویر پیدا نشد", "در حال جستجوی شماره…"],
"ur":["انوائس نمبر اسکینر", "کیمرہ انوائس کے اوپر، کسٹمر والی لائن پر رکھیں", "ٹارچ", "گیلری سے", "دستی اندراج", "ترتیبات", "کال", "واٹس ایپ", "کاپی", "نیا اسکین", "نمبر کاپی ہو گیا", "غلط نمبر، درست کر کے دوبارہ کوشش کریں", "واٹس ایپ انسٹال نہیں", "ایپ کو کیمرہ اجازت درکار ہے", "کیمرہ اجازت دیں", "درست نمبر منتخب کریں", "کسٹمر نمبر", "تیار واٹس ایپ پیغام", "پیغام پیش نظارہ", "آرڈر کی ادائیگی نہیں ہوئی", "براہ راست کال", "ڈائلر کے بجائے فوراً کال کرتا ہے (اجازت مانگے گا)", "زبان", "واپس", "ٹھیک ہے", "منسوخ", "نمبر دستی درج کریں", "05xxxxxxxx", "تصویر میں نمبر نہیں ملا", "نمبر تلاش ہو رہا ہے…"],
"id":["Pemindai Nomor Faktur", "Arahkan kamera ke bagian atas faktur, baris pelanggan", "Senter", "Dari galeri", "Input manual", "Pengaturan", "Telepon", "WhatsApp", "Salin", "Pindai baru", "Nomor disalin", "Nomor tidak valid, perbaiki dulu", "WhatsApp belum terpasang", "Aplikasi butuh izin kamera", "Izinkan kamera", "Pilih nomor yang benar", "Nomor pelanggan", "Pesan WhatsApp siap", "Pratinjau pesan", "Pesanan belum dibayar", "Panggilan langsung", "Langsung menelepon, bukan membuka dialer (minta izin)", "Bahasa", "Kembali", "OK", "Batal", "Masukkan nomor manual", "05xxxxxxxx", "Nomor tidak ditemukan di gambar", "Mencari nomor…"],
"ms":["Pengimbas Nombor Invois", "Halakan kamera ke atas invois, baris pelanggan", "Lampu suluh", "Dari galeri", "Input manual", "Tetapan", "Panggil", "WhatsApp", "Salin", "Imbas baharu", "Nombor disalin", "Nombor tidak sah, betulkan dahulu", "WhatsApp tidak dipasang", "Apl perlukan kebenaran kamera", "Benarkan kamera", "Pilih nombor yang betul", "Nombor pelanggan", "Mesej WhatsApp sedia", "Pratonton mesej", "Pesanan belum dibayar", "Panggilan terus", "Terus memanggil, bukan membuka pendail (minta kebenaran)", "Bahasa", "Kembali", "OK", "Batal", "Masukkan nombor manual", "05xxxxxxxx", "Nombor tidak ditemui dalam imej", "Mencari nombor…"],
"hi":["इनवॉइस नंबर स्कैनर", "कैमरा इनवॉइस के ऊपर, ग्राहक वाली पंक्ति पर रखें", "टॉर्च", "गैलरी से", "मैनुअल एंट्री", "सेटिंग्स", "कॉल", "WhatsApp", "कॉपी", "नया स्कैन", "नंबर कॉपी हुआ", "गलत नंबर, ठीक करके फिर कोशिश करें", "WhatsApp इंस्टॉल नहीं है", "ऐप को कैमरा अनुमति चाहिए", "कैमरा अनुमति दें", "सही नंबर चुनें", "ग्राहक नंबर", "तैयार WhatsApp संदेश", "संदेश पूर्वावलोकन", "ऑर्डर का भुगतान नहीं हुआ", "सीधी कॉल", "डायलर की जगह तुरंत कॉल करता है (अनुमति मांगेगा)", "भाषा", "वापस", "ठीक है", "रद्द करें", "नंबर मैनुअल डालें", "05xxxxxxxx", "छवि में नंबर नहीं मिला", "नंबर खोजा जा रहा है…"],
"bn":["ইনভয়েস নম্বর স্ক্যানার", "ক্যামেরা ইনভয়েসের উপরে, গ্রাহকের লাইনে ধরুন", "টর্চ", "গ্যালারি থেকে", "ম্যানুয়াল এন্ট্রি", "সেটিংস", "কল", "WhatsApp", "কপি", "নতুন স্ক্যান", "নম্বর কপি হয়েছে", "ভুল নম্বর, ঠিক করে আবার চেষ্টা করুন", "WhatsApp ইনস্টল নেই", "অ্যাপের ক্যামেরা অনুমতি লাগবে", "ক্যামেরা অনুমতি দিন", "সঠিক নম্বর বেছে নিন", "গ্রাহকের নম্বর", "প্রস্তুত WhatsApp বার্তা", "বার্তার প্রিভিউ", "অর্ডার পরিশোধ হয়নি", "সরাসরি কল", "ডায়ালারের বদলে সরাসরি কল করে (অনুমতি চাইবে)", "ভাষা", "ফিরে যান", "ঠিক আছে", "বাতিল", "নম্বর ম্যানুয়ালি দিন", "05xxxxxxxx", "ছবিতে নম্বর পাওয়া যায়নি", "নম্বর খোঁজা হচ্ছে…"],
"zh-CN":["发票号码扫描器", "将相机对准发票顶部客户那一行", "手电筒", "从相册", "手动输入", "设置", "拨打", "WhatsApp", "复制", "重新扫描", "号码已复制", "号码无效，请修正后重试", "未安装 WhatsApp", "应用需要相机权限", "允许相机", "选择正确的号码", "客户号码", "WhatsApp 预设消息", "消息预览", "订单未付款", "直接拨打", "直接拨打而非打开拨号盘（会请求权限）", "语言", "返回", "确定", "取消", "手动输入号码", "05xxxxxxxx", "图片中未找到号码", "正在查找号码…"],
"ja":["請求書番号スキャナー", "カメラを請求書の上部、お客様の行に向けてください", "ライト", "ギャラリーから", "手動入力", "設定", "電話", "WhatsApp", "コピー", "再スキャン", "番号をコピーしました", "無効な番号です。修正してください", "WhatsAppがインストールされていません", "カメラの許可が必要です", "カメラを許可", "正しい番号を選択", "お客様の番号", "WhatsApp定型メッセージ", "メッセージプレビュー", "注文は未払い", "直接発信", "ダイヤル画面ではなく直接発信します（許可を求めます）", "言語", "戻る", "OK", "キャンセル", "番号を手動入力", "05xxxxxxxx", "画像に番号が見つかりません", "番号を探しています…"],
"ko":["송장 번호 스캐너", "카메라를 송장 상단 고객 줄로 향하세요", "손전등", "갤러리에서", "수동 입력", "설정", "전화", "WhatsApp", "복사", "새 스캔", "번호가 복사되었습니다", "잘못된 번호입니다. 수정 후 다시 시도하세요", "WhatsApp이 설치되지 않았습니다", "카메라 권한이 필요합니다", "카메라 허용", "올바른 번호 선택", "고객 번호", "WhatsApp 준비 메시지", "메시지 미리보기", "주문 미결제", "바로 전화", "다이얼러 대신 바로 전화합니다(권한 요청)", "언어", "뒤로", "확인", "취소", "번호 수동 입력", "05xxxxxxxx", "이미지에서 번호를 찾지 못했습니다", "번호 찾는 중…"],
"pl":["Skaner numeru z faktury", "Skieruj aparat na górę faktury, wiersz klienta", "Latarka", "Z galerii", "Wpisz ręcznie", "Ustawienia", "Zadzwoń", "WhatsApp", "Kopiuj", "Nowe skanowanie", "Skopiowano numer", "Nieprawidłowy numer, popraw go", "WhatsApp nie jest zainstalowany", "Aplikacja potrzebuje dostępu do aparatu", "Zezwól na aparat", "Wybierz właściwy numer", "Numer klienta", "Gotowa wiadomość WhatsApp", "Podgląd wiadomości", "Zamówienie nieopłacone", "Bezpośrednie połączenie", "Dzwoni od razu zamiast otwierać dialer (poprosi o zgodę)", "Język", "Wstecz", "OK", "Anuluj", "Wpisz numer ręcznie", "05xxxxxxxx", "Nie znaleziono numeru na obrazie", "Szukam numeru…"],
"nl":["Factuurnummerscanner", "Richt de camera op de bovenkant van de factuur, de klantregel", "Zaklamp", "Uit galerij", "Handmatig invoeren", "Instellingen", "Bellen", "WhatsApp", "Kopiëren", "Nieuwe scan", "Nummer gekopieerd", "Ongeldig nummer, corrigeer het", "WhatsApp is niet geïnstalleerd", "De app heeft cameratoegang nodig", "Camera toestaan", "Kies het juiste nummer", "Klantnummer", "Klaar WhatsApp-bericht", "Berichtvoorbeeld", "Bestelling onbetaald", "Direct bellen", "Belt direct in plaats van kiezer te openen (vraagt toestemming)", "Taal", "Terug", "OK", "Annuleren", "Nummer handmatig invoeren", "05xxxxxxxx", "Geen nummer gevonden in afbeelding", "Nummer zoeken…"],
"sv":["Fakturanummerskanner", "Rikta kameran mot fakturans topp, kundraden", "Ficklampa", "Från galleri", "Manuell inmatning", "Inställningar", "Ring", "WhatsApp", "Kopiera", "Ny skanning", "Nummer kopierat", "Ogiltigt nummer, rätta det", "WhatsApp är inte installerat", "Appen behöver kameratillstånd", "Tillåt kamera", "Välj rätt nummer", "Kundnummer", "Färdigt WhatsApp-meddelande", "Meddelandeförhandsvisning", "Beställningen är obetald", "Direktsamtal", "Ringer direkt i stället för uppringaren (ber om tillstånd)", "Språk", "Tillbaka", "OK", "Avbryt", "Ange nummer manuellt", "05xxxxxxxx", "Inget nummer hittades i bilden", "Söker nummer…"],
"no":["Fakturanummerskanner", "Rett kameraet mot toppen av fakturaen, kundelinjen", "Lommelykt", "Fra galleri", "Manuell inntasting", "Innstillinger", "Ring", "WhatsApp", "Kopier", "Ny skanning", "Nummer kopiert", "Ugyldig nummer, rett det", "WhatsApp er ikke installert", "Appen trenger kameratilgang", "Tillat kamera", "Velg riktig nummer", "Kundenummer", "Ferdig WhatsApp-melding", "Meldingsforhåndsvisning", "Bestillingen er ubetalt", "Direkteanrop", "Ringer direkte i stedet for oppringeren (ber om tillatelse)", "Språk", "Tilbake", "OK", "Avbryt", "Skriv nummer manuelt", "05xxxxxxxx", "Fant ikke nummer i bildet", "Søker etter nummer…"],
"da":["Fakturanummerscanner", "Ret kameraet mod toppen af fakturaen, kundelinjen", "Lommelygte", "Fra galleri", "Manuel indtastning", "Indstillinger", "Ring op", "WhatsApp", "Kopiér", "Ny scanning", "Nummer kopieret", "Ugyldigt nummer, ret det", "WhatsApp er ikke installeret", "Appen skal bruge kameraadgang", "Tillad kamera", "Vælg det rigtige nummer", "Kundenummer", "Klar WhatsApp-besked", "Beskedforhåndsvisning", "Ordren er ubetalt", "Direkte opkald", "Ringer direkte i stedet for opkalderen (beder om tilladelse)", "Sprog", "Tilbage", "OK", "Annuller", "Indtast nummer manuelt", "05xxxxxxxx", "Intet nummer fundet i billedet", "Søger efter nummer…"],
"fi":["Laskunumeroskanneri", "Suuntaa kamera laskun yläosaan, asiakasriville", "Taskulamppu", "Gallerian kautta", "Manuaalinen syöttö", "Asetukset", "Soita", "WhatsApp", "Kopioi", "Uusi skannaus", "Numero kopioitu", "Virheellinen numero, korjaa se", "WhatsAppia ei ole asennettu", "Sovellus tarvitsee kameraluvan", "Salli kamera", "Valitse oikea numero", "Asiakkaan numero", "Valmis WhatsApp-viesti", "Viestin esikatselu", "Tilaus maksamatta", "Suora soitto", "Soittaa heti valitsimen avaamisen sijaan (pyytää lupaa)", "Kieli", "Takaisin", "OK", "Peruuta", "Syötä numero manuaalisesti", "05xxxxxxxx", "Numeroa ei löytynyt kuvasta", "Etsitään numeroa…"],
"el":["Σαρωτής αριθμού τιμολογίου", "Στρέψτε την κάμερα στο πάνω μέρος του τιμολογίου, στη γραμμή πελάτη", "Φακός", "Από συλλογή", "Χειροκίνητη εισαγωγή", "Ρυθμίσεις", "Κλήση", "WhatsApp", "Αντιγραφή", "Νέα σάρωση", "Ο αριθμός αντιγράφηκε", "Μη έγκυρος αριθμός, διορθώστε τον", "Το WhatsApp δεν είναι εγκατεστημένο", "Η εφαρμογή χρειάζεται άδεια κάμερας", "Επιτρέψτε κάμερα", "Επιλέξτε σωστό αριθμό", "Αριθμός πελάτη", "Έτοιμο μήνυμα WhatsApp", "Προεπισκόπηση μηνύματος", "Η παραγγελία είναι απλήρωτη", "Άμεση κλήση", "Καλεί αμέσως αντί για το πληκτρολόγιο (ζητά άδεια)", "Γλώσσα", "Πίσω", "OK", "Ακύρωση", "Εισαγωγή αριθμού χειροκίνητα", "05xxxxxxxx", "Δεν βρέθηκε αριθμός στην εικόνα", "Αναζήτηση αριθμού…"],
"he":["סורק מספר חשבונית", "כוון את המצלמה לחלק העליון של החשבונית, שורת הלקוח", "פנס", "מהגלריה", "הזנה ידנית", "הגדרות", "התקשר", "WhatsApp", "העתק", "סריקה חדשה", "המספר הועתק", "מספר לא תקין, תקן ונסה שוב", "WhatsApp לא מותקן", "האפליקציה צריכה הרשאת מצלמה", "אפשר מצלמה", "בחר את המספר הנכון", "מספר הלקוח", "הודעת WhatsApp מוכנה", "תצוגה מקדימה", "ההזמנה לא שולמה", "חיוג ישיר", "מחייג מיד במקום לפתוח חייגן (יבקש הרשאה)", "שפה", "חזרה", "אישור", "ביטול", "הזן מספר ידנית", "05xxxxxxxx", "לא נמצא מספר בתמונה", "מחפש מספר…"],
"th":["เครื่องสแกนหมายเลขใบแจ้งหนี้", "เล็งกล้องไปที่ด้านบนของใบแจ้งหนี้ บรรทัดลูกค้า", "ไฟฉาย", "จากแกลเลอรี", "ป้อนเอง", "การตั้งค่า", "โทร", "WhatsApp", "คัดลอก", "สแกนใหม่", "คัดลอกหมายเลขแล้ว", "หมายเลขไม่ถูกต้อง แก้ไขแล้วลองใหม่", "ไม่ได้ติดตั้ง WhatsApp", "แอปต้องการสิทธิ์กล้อง", "อนุญาตกล้อง", "เลือกหมายเลขที่ถูกต้อง", "หมายเลขลูกค้า", "ข้อความ WhatsApp สำเร็จรูป", "ตัวอย่างข้อความ", "ออเดอร์ยังไม่ได้ชำระ", "โทรทันที", "โทรทันทีแทนการเปิดแป้นโทร (จะขอสิทธิ์)", "ภาษา", "กลับ", "ตกลง", "ยกเลิก", "ป้อนหมายเลขเอง", "05xxxxxxxx", "ไม่พบหมายเลขในรูปภาพ", "กำลังค้นหาหมายเลข…"],
"vi":["Máy quét số hóa đơn", "Hướng máy ảnh lên đầu hóa đơn, dòng khách hàng", "Đèn pin", "Từ thư viện", "Nhập tay", "Cài đặt", "Gọi", "WhatsApp", "Sao chép", "Quét mới", "Đã sao chép số", "Số không hợp lệ, hãy sửa lại", "Chưa cài WhatsApp", "Ứng dụng cần quyền máy ảnh", "Cho phép máy ảnh", "Chọn số đúng", "Số khách hàng", "Tin nhắn WhatsApp soạn sẵn", "Xem trước tin nhắn", "Đơn hàng chưa thanh toán", "Gọi trực tiếp", "Gọi ngay thay vì mở trình quay số (sẽ xin quyền)", "Ngôn ngữ", "Quay lại", "OK", "Hủy", "Nhập số thủ công", "05xxxxxxxx", "Không tìm thấy số trong ảnh", "Đang tìm số…"],
"cs":["Skener čísla z faktury", "Namiřte fotoaparát na horní část faktury, řádek zákazníka", "Svítilna", "Z galerie", "Ruční zadání", "Nastavení", "Zavolat", "WhatsApp", "Kopírovat", "Nové skenování", "Číslo zkopírováno", "Neplatné číslo, opravte ho", "WhatsApp není nainstalován", "Aplikace potřebuje oprávnění fotoaparátu", "Povolit fotoaparát", "Vyberte správné číslo", "Číslo zákazníka", "Hotová zpráva WhatsApp", "Náhled zprávy", "Objednávka nezaplacená", "Přímé volání", "Volá hned místo otevření dialeru (vyžádá oprávnění)", "Jazyk", "Zpět", "OK", "Zrušit", "Zadat číslo ručně", "05xxxxxxxx", "V obrázku nebylo číslo nalezeno", "Hledám číslo…"],
"ro":["Scaner număr factură", "Îndreptați camera spre partea de sus a facturii, rândul clientului", "Lanternă", "Din galerie", "Introducere manuală", "Setări", "Apelați", "WhatsApp", "Copiază", "Scanare nouă", "Număr copiat", "Număr invalid, corectați-l", "WhatsApp nu este instalat", "Aplicația are nevoie de permisiunea camerei", "Permiteți camera", "Alegeți numărul corect", "Numărul clientului", "Mesaj WhatsApp pregătit", "Previzualizare mesaj", "Comanda este neplătită", "Apel direct", "Sună imediat în loc să deschidă dialerul (cere permisiune)", "Limbă", "Înapoi", "OK", "Anulați", "Introduceți numărul manual", "05xxxxxxxx", "Nu s-a găsit niciun număr în imagine", "Caut numărul…"],
"hu":["Számlaszám-szkenner", "Irányítsa a kamerát a számla tetejére, az ügyfél sorára", "Zseblámpa", "Galériából", "Kézi bevitel", "Beállítások", "Hívás", "WhatsApp", "Másolás", "Új szkennelés", "Szám másolva", "Érvénytelen szám, javítsa ki", "A WhatsApp nincs telepítve", "Az alkalmazásnak kameraengedély kell", "Kamera engedélyezése", "Válassza a helyes számot", "Ügyfél száma", "Kész WhatsApp-üzenet", "Üzenet előnézete", "A rendelés nincs kifizetve", "Közvetlen hívás", "Azonnal hív a tárcsázó helyett (engedélyt kér)", "Nyelv", "Vissza", "OK", "Mégse", "Szám kézi bevitele", "05xxxxxxxx", "Nem található szám a képen", "Szám keresése…"],
}

# نصوص 1.0.1 بترتيب: ocr_failed, camera_failed, crash_title, crash_hint,
# copy_report, share, close
EXTRA = {
"ar":["تعذّرت تهيئة قارئ النص، استخدم الإدخال اليدوي", "تعذّر فتح الكاميرا، جرّب الإدخال اليدوي أو المعرض", "حدث انهيار في المرة السابقة", "انسخ هذا التقرير وأرسله للمطوّر ليعرف السبب", "نسخ التقرير", "مشاركة", "إغلاق"],
"en":["Text reader failed to start; use manual entry", "Could not open the camera; try manual entry or gallery", "The app crashed last time", "Copy this report and send it to the developer", "Copy report", "Share", "Close"],
"ru":["Не удалось запустить распознавание; введите номер вручную", "Не удалось открыть камеру; введите вручную или выберите из галереи", "В прошлый раз приложение аварийно закрылось", "Скопируйте этот отчёт и отправьте разработчику", "Копировать отчёт", "Поделиться", "Закрыть"],
"uk":["Не вдалося запустити розпізнавання; введіть номер вручну", "Не вдалося відкрити камеру; введіть вручну або виберіть із галереї", "Минулого разу застосунок аварійно закрився", "Скопіюйте цей звіт і надішліть розробнику", "Копіювати звіт", "Поділитися", "Закрити"],
"de":["Texterkennung konnte nicht starten; bitte manuell eingeben", "Kamera konnte nicht geöffnet werden; manuell eingeben oder Galerie nutzen", "Die App ist beim letzten Mal abgestürzt", "Kopieren Sie diesen Bericht und senden Sie ihn an den Entwickler", "Bericht kopieren", "Teilen", "Schließen"],
"fr":["Le lecteur de texte n'a pas démarré ; saisissez le numéro manuellement", "Impossible d'ouvrir l'appareil photo ; saisie manuelle ou galerie", "L'application a planté la dernière fois", "Copiez ce rapport et envoyez-le au développeur", "Copier le rapport", "Partager", "Fermer"],
"es":["El lector de texto no se inició; introduce el número manualmente", "No se pudo abrir la cámara; entrada manual o galería", "La aplicación se cerró inesperadamente la vez anterior", "Copia este informe y envíalo al desarrollador", "Copiar informe", "Compartir", "Cerrar"],
"it":["Il lettore di testo non si è avviato; inserisci il numero manualmente", "Impossibile aprire la fotocamera; inserimento manuale o galleria", "L'app si è chiusa in modo anomalo l'ultima volta", "Copia questo rapporto e invialo allo sviluppatore", "Copia rapporto", "Condividi", "Chiudi"],
"pt":["O leitor de texto não iniciou; introduza o número manualmente", "Não foi possível abrir a câmara; introdução manual ou galeria", "A aplicação falhou da última vez", "Copie este relatório e envie-o ao programador", "Copiar relatório", "Partilhar", "Fechar"],
"tr":["Metin okuyucu başlatılamadı; numarayı elle girin", "Kamera açılamadı; elle giriş veya galeriyi deneyin", "Uygulama geçen sefer çöktü", "Bu raporu kopyalayıp geliştiriciye gönderin", "Raporu kopyala", "Paylaş", "Kapat"],
"fa":["خواننده متن شروع نشد؛ شماره را دستی وارد کنید", "دوربین باز نشد؛ ورود دستی یا گالری را امتحان کنید", "برنامه دفعه قبل از کار افتاد", "این گزارش را کپی کنید و برای توسعه‌دهنده بفرستید", "کپی گزارش", "اشتراک‌گذاری", "بستن"],
"ur":["متن پڑھنے والا شروع نہ ہو سکا؛ نمبر دستی درج کریں", "کیمرہ نہ کھل سکا؛ دستی اندراج یا گیلری آزمائیں", "پچھلی بار ایپ کریش ہو گئی تھی", "یہ رپورٹ کاپی کر کے ڈویلپر کو بھیجیں", "رپورٹ کاپی کریں", "شیئر کریں", "بند کریں"],
"id":["Pembaca teks gagal dimulai; masukkan nomor manual", "Kamera tidak dapat dibuka; coba input manual atau galeri", "Aplikasi mogok terakhir kali", "Salin laporan ini dan kirim ke pengembang", "Salin laporan", "Bagikan", "Tutup"],
"ms":["Pembaca teks gagal dimulakan; masukkan nombor secara manual", "Kamera tidak dapat dibuka; cuba input manual atau galeri", "Aplikasi ranap kali terakhir", "Salin laporan ini dan hantar kepada pembangun", "Salin laporan", "Kongsi", "Tutup"],
"hi":["टेक्स्ट रीडर शुरू नहीं हुआ; नंबर मैन्युअल डालें", "कैमरा नहीं खुला; मैन्युअल इनपुट या गैलरी आज़माएँ", "पिछली बार ऐप क्रैश हो गया था", "यह रिपोर्ट कॉपी करके डेवलपर को भेजें", "रिपोर्ट कॉपी करें", "साझा करें", "बंद करें"],
"bn":["টেক্সট রিডার শুরু হয়নি; নম্বর ম্যানুয়ালি দিন", "ক্যামেরা খোলা যায়নি; ম্যানুয়াল ইনপুট বা গ্যালারি চেষ্টা করুন", "গতবার অ্যাপটি ক্র্যাশ করেছিল", "এই রিপোর্টটি কপি করে ডেভেলপারকে পাঠান", "রিপোর্ট কপি করুন", "শেয়ার করুন", "বন্ধ করুন"],
"zh-CN":["文字识别启动失败，请手动输入号码", "无法打开相机，请手动输入或从相册选择", "应用上次崩溃了", "复制此报告并发送给开发者", "复制报告", "分享", "关闭"],
"ja":["テキスト読み取りを開始できませんでした。手動で入力してください", "カメラを開けませんでした。手動入力かギャラリーをお試しください", "前回アプリがクラッシュしました", "このレポートをコピーして開発者に送ってください", "レポートをコピー", "共有", "閉じる"],
"ko":["텍스트 리더를 시작하지 못했습니다. 수동으로 입력하세요", "카메라를 열 수 없습니다. 수동 입력이나 갤러리를 시도하세요", "지난번에 앱이 충돌했습니다", "이 보고서를 복사해 개발자에게 보내세요", "보고서 복사", "공유", "닫기"],
"pl":["Nie udało się uruchomić czytnika tekstu; wpisz numer ręcznie", "Nie udało się otworzyć aparatu; wpisz ręcznie lub wybierz z galerii", "Aplikacja ostatnio uległa awarii", "Skopiuj ten raport i wyślij go do programisty", "Kopiuj raport", "Udostępnij", "Zamknij"],
"nl":["Tekstlezer kon niet starten; voer het nummer handmatig in", "Camera kon niet worden geopend; probeer handmatige invoer of galerij", "De app crashte de vorige keer", "Kopieer dit rapport en stuur het naar de ontwikkelaar", "Rapport kopiëren", "Delen", "Sluiten"],
"sv":["Textläsaren kunde inte starta; ange numret manuellt", "Kunde inte öppna kameran; prova manuell inmatning eller galleri", "Appen kraschade förra gången", "Kopiera rapporten och skicka den till utvecklaren", "Kopiera rapport", "Dela", "Stäng"],
"no":["Tekstleseren kunne ikke starte; skriv inn nummeret manuelt", "Kunne ikke åpne kameraet; prøv manuell inntasting eller galleri", "Appen krasjet forrige gang", "Kopier rapporten og send den til utvikleren", "Kopier rapport", "Del", "Lukk"],
"da":["Tekstlæseren kunne ikke starte; indtast nummeret manuelt", "Kunne ikke åbne kameraet; prøv manuel indtastning eller galleri", "Appen gik ned sidste gang", "Kopiér rapporten og send den til udvikleren", "Kopiér rapport", "Del", "Luk"],
"fi":["Tekstinlukijaa ei voitu käynnistää; syötä numero manuaalisesti", "Kameraa ei voitu avata; kokeile manuaalista syöttöä tai galleriaa", "Sovellus kaatui viime kerralla", "Kopioi raportti ja lähetä se kehittäjälle", "Kopioi raportti", "Jaa", "Sulje"],
"el":["Ο αναγνώστης κειμένου δεν ξεκίνησε· εισαγάγετε τον αριθμό χειροκίνητα", "Δεν ήταν δυνατό το άνοιγμα της κάμερας· δοκιμάστε χειροκίνητη εισαγωγή ή συλλογή", "Η εφαρμογή κατέρρευσε την προηγούμενη φορά", "Αντιγράψτε αυτή την αναφορά και στείλτε την στον προγραμματιστή", "Αντιγραφή αναφοράς", "Κοινοποίηση", "Κλείσιμο"],
"he":["קורא הטקסט לא הופעל; הזן את המספר ידנית", "לא ניתן לפתוח את המצלמה; נסה הזנה ידנית או גלריה", "האפליקציה קרסה בפעם הקודמת", "העתק את הדוח ושלח אותו למפתח", "העתקת דוח", "שיתוף", "סגירה"],
"th":["ตัวอ่านข้อความเริ่มไม่ได้ กรุณาป้อนหมายเลขเอง", "เปิดกล้องไม่ได้ ลองป้อนเองหรือเลือกจากแกลเลอรี", "แอปขัดข้องเมื่อครั้งก่อน", "คัดลอกรายงานนี้แล้วส่งให้นักพัฒนา", "คัดลอกรายงาน", "แชร์", "ปิด"],
"vi":["Trình đọc văn bản không khởi động được; hãy nhập số thủ công", "Không mở được máy ảnh; thử nhập tay hoặc thư viện", "Ứng dụng đã bị treo lần trước", "Sao chép báo cáo này và gửi cho nhà phát triển", "Sao chép báo cáo", "Chia sẻ", "Đóng"],
"cs":["Čtečku textu se nepodařilo spustit; zadejte číslo ručně", "Fotoaparát se nepodařilo otevřít; zkuste ruční zadání nebo galerii", "Aplikace minule spadla", "Zkopírujte tuto zprávu a pošlete ji vývojáři", "Kopírovat zprávu", "Sdílet", "Zavřít"],
"ro":["Cititorul de text nu a pornit; introduceți numărul manual", "Camera nu a putut fi deschisă; încercați introducerea manuală sau galeria", "Aplicația s-a blocat data trecută", "Copiați acest raport și trimiteți-l dezvoltatorului", "Copiază raportul", "Distribuie", "Închide"],
"hu":["A szövegolvasó nem indult el; adja meg a számot kézzel", "A kamerát nem sikerült megnyitni; próbálja a kézi bevitelt vagy a galériát", "Az alkalmazás legutóbb összeomlott", "Másolja ki ezt a jelentést, és küldje el a fejlesztőnek", "Jelentés másolása", "Megosztás", "Bezárás"],
}

# reading_image / no_number_hint / image_read_failed (1.0.2: تغذية راجعة للمعرض)
EXTRA2 = {
"ar":["جارٍ قراءة الصورة…","جرّب صورة أقرب لأعلى الفاتورة عند سطر العميل، أو أدخل الرقم يدويًا","تعذّرت قراءة ملف الصورة، جرّب صورة أخرى أو أدخل الرقم يدويًا"],
"en":["Reading the image…","Try a closer photo of the top of the invoice at the customer line, or enter the number manually","Could not read the image file; try another image or enter the number manually"],
"ru":["Читаю изображение…","Попробуйте фото ближе к верху чека, строке клиента, или введите номер вручную","Не удалось прочитать файл изображения; попробуйте другое или введите номер вручную"],
"uk":["Читаю зображення…","Спробуйте фото ближче до верху чека, рядка клієнта, або введіть номер вручну","Не вдалося прочитати файл зображення; спробуйте інше або введіть номер вручну"],
"de":["Bild wird gelesen…","Versuchen Sie ein näheres Foto vom oberen Teil der Rechnung an der Kundenzeile oder geben Sie die Nummer manuell ein","Bilddatei konnte nicht gelesen werden; anderes Bild versuchen oder Nummer manuell eingeben"],
"fr":["Lecture de l'image…","Essayez une photo plus proche du haut de la facture, à la ligne du client, ou saisissez le numéro manuellement","Impossible de lire le fichier image ; essayez une autre image ou saisissez le numéro manuellement"],
"es":["Leyendo la imagen…","Prueba una foto más cercana de la parte superior de la factura, en la línea del cliente, o introduce el número manualmente","No se pudo leer el archivo de imagen; prueba otra imagen o introduce el número manualmente"],
"it":["Lettura dell'immagine…","Prova una foto più ravvicinata della parte superiore della fattura, alla riga del cliente, o inserisci il numero manualmente","Impossibile leggere il file immagine; prova un'altra immagine o inserisci il numero manualmente"],
"pt":["A ler a imagem…","Experimente uma foto mais próxima do topo da fatura, na linha do cliente, ou introduza o número manualmente","Não foi possível ler o ficheiro de imagem; experimente outra imagem ou introduza o número manualmente"],
"tr":["Görüntü okunuyor…","Faturanın üst kısmına, müşteri satırına daha yakın bir fotoğraf deneyin veya numarayı elle girin","Görüntü dosyası okunamadı; başka bir görüntü deneyin veya numarayı elle girin"],
"fa":["در حال خواندن تصویر…","عکس نزدیک‌تری از بالای فاکتور، سطر مشتری، بگیرید یا شماره را دستی وارد کنید","خواندن فایل تصویر ممکن نشد؛ تصویر دیگری امتحان کنید یا شماره را دستی وارد کنید"],
"ur":["تصویر پڑھی جا رہی ہے…","رسید کے اوپر کسٹمر والی لائن کی قریب سے تصویر لیں، یا نمبر دستی طور پر درج کریں","تصویر کی فائل نہیں پڑھی جا سکی؛ دوسری تصویر آزمائیں یا نمبر دستی درج کریں"],
"id":["Membaca gambar…","Coba foto lebih dekat dari bagian atas faktur di baris pelanggan, atau masukkan nomor secara manual","File gambar tidak dapat dibaca; coba gambar lain atau masukkan nomor secara manual"],
"ms":["Membaca imej…","Cuba foto lebih dekat bahagian atas invois pada baris pelanggan, atau masukkan nombor secara manual","Fail imej tidak dapat dibaca; cuba imej lain atau masukkan nombor secara manual"],
"hi":["छवि पढ़ी जा रही है…","चालान के ऊपरी हिस्से में ग्राहक पंक्ति की नज़दीकी फ़ोटो लें, या नंबर मैन्युअल डालें","छवि फ़ाइल नहीं पढ़ी जा सकी; दूसरी छवि आज़माएँ या नंबर मैन्युअल डालें"],
"bn":["ছবি পড়া হচ্ছে…","চালানের উপরের অংশে গ্রাহকের লাইনের কাছ থেকে ছবি তুলুন, অথবা নম্বরটি ম্যানুয়ালি দিন","ছবির ফাইল পড়া যায়নি; অন্য ছবি চেষ্টা করুন অথবা নম্বরটি ম্যানুয়ালি দিন"],
"zh-CN":["正在读取图片…","请拍一张更靠近发票顶部客户行的照片，或手动输入号码","无法读取图片文件；请换一张图片或手动输入号码"],
"ja":["画像を読み取っています…","請求書上部のお客様の行に近い写真を撮るか、番号を手動で入力してください","画像ファイルを読み取れませんでした。別の画像を試すか、番号を手動で入力してください"],
"ko":["이미지를 읽는 중…","송장 상단 고객 줄에 더 가까운 사진을 찍거나 번호를 수동으로 입력하세요","이미지 파일을 읽을 수 없습니다. 다른 이미지를 시도하거나 번호를 수동으로 입력하세요"],
"pl":["Odczytywanie obrazu…","Spróbuj zrobić zdjęcie bliżej góry faktury, wiersza klienta, albo wpisz numer ręcznie","Nie udało się odczytać pliku obrazu; spróbuj innego obrazu albo wpisz numer ręcznie"],
"nl":["Afbeelding lezen…","Maak een foto dichter bij de bovenkant van de factuur, bij de klantregel, of voer het nummer handmatig in","Kan het afbeeldingsbestand niet lezen; probeer een andere afbeelding of voer het nummer handmatig in"],
"sv":["Läser bilden…","Ta en närmare bild av fakturans topp vid kundraden, eller ange numret manuellt","Det gick inte att läsa bildfilen; prova en annan bild eller ange numret manuellt"],
"no":["Leser bildet…","Ta et nærmere bilde av toppen av fakturaen ved kundelinjen, eller skriv inn nummeret manuelt","Kunne ikke lese bildefilen; prøv et annet bilde eller skriv inn nummeret manuelt"],
"da":["Læser billedet…","Tag et billede tættere på toppen af fakturaen ved kundelinjen, eller indtast nummeret manuelt","Kunne ikke læse billedfilen; prøv et andet billede eller indtast nummeret manuelt"],
"fi":["Luetaan kuvaa…","Ota lähempi kuva laskun yläosasta asiakasrivin kohdalta tai syötä numero manuaalisesti","Kuvatiedostoa ei voitu lukea; kokeile toista kuvaa tai syötä numero manuaalisesti"],
"el":["Ανάγνωση εικόνας…","Δοκιμάστε μια πιο κοντινή φωτογραφία του επάνω μέρους του τιμολογίου στη γραμμή πελάτη ή εισαγάγετε τον αριθμό χειροκίνητα","Δεν ήταν δυνατή η ανάγνωση του αρχείου εικόνας· δοκιμάστε άλλη εικόνα ή εισαγάγετε τον αριθμό χειροκίνητα"],
"he":["קורא את התמונה…","נסה תמונה קרובה יותר של חלקה העליון של החשבונית בשורת הלקוח, או הזן את המספר ידנית","לא ניתן לקרוא את קובץ התמונה; נסה תמונה אחרת או הזן את המספר ידנית"],
"th":["กำลังอ่านรูปภาพ…","ลองถ่ายภาพใกล้ด้านบนของใบแจ้งหนี้ตรงบรรทัดลูกค้า หรือป้อนหมายเลขเอง","อ่านไฟล์รูปภาพไม่ได้ ลองรูปอื่นหรือป้อนหมายเลขเอง"],
"vi":["Đang đọc hình ảnh…","Hãy chụp ảnh gần hơn phần trên của hóa đơn ở dòng khách hàng, hoặc nhập số thủ công","Không đọc được tệp hình ảnh; hãy thử hình khác hoặc nhập số thủ công"],
"cs":["Čtení obrázku…","Zkuste bližší fotografii horní části faktury u řádku zákazníka, nebo zadejte číslo ručně","Soubor obrázku se nepodařilo přečíst; zkuste jiný obrázek nebo zadejte číslo ručně"],
"ro":["Se citește imaginea…","Încercați o fotografie mai apropiată a părții de sus a facturii, la rândul clientului, sau introduceți numărul manual","Fișierul imagine nu a putut fi citit; încercați altă imagine sau introduceți numărul manual"],
"hu":["Kép olvasása…","Próbáljon közelebbi fotót a számla tetejéről az ügyfél soránál, vagy adja meg a számot kézzel","A képfájlt nem sikerült beolvasni; próbáljon másik képet, vagy adja meg a számot kézzel"],
}

# diag_toggle / test_ocr / diag_frames / last_ocr / ocr_error (1.0.3: تشخيص ظاهر)
EXTRA3 = {
"ar":["إظهار سطر التشخيص", "اختبار قارئ النص", "إطارات", "آخر قراءة", "خطأ القراءة"],
"en":["Show diagnostics line", "Test text reader", "Frames", "Last read", "Read error"],
"ru":["Показывать строку диагностики", "Проверить распознавание текста", "Кадры", "Последнее чтение", "Ошибка чтения"],
"uk":["Показувати рядок діагностики", "Перевірити розпізнавання тексту", "Кадри", "Останнє читання", "Помилка читання"],
"de":["Diagnosezeile anzeigen", "Texterkennung testen", "Bilder", "Zuletzt gelesen", "Lesefehler"],
"fr":["Afficher la ligne de diagnostic", "Tester le lecteur de texte", "Images", "Dernière lecture", "Erreur de lecture"],
"es":["Mostrar línea de diagnóstico", "Probar lector de texto", "Fotogramas", "Última lectura", "Error de lectura"],
"it":["Mostra riga di diagnostica", "Prova lettore di testo", "Fotogrammi", "Ultima lettura", "Errore di lettura"],
"pt":["Mostrar linha de diagnóstico", "Testar leitor de texto", "Quadros", "Última leitura", "Erro de leitura"],
"tr":["Tanı satırını göster", "Metin okuyucuyu test et", "Kareler", "Son okuma", "Okuma hatası"],
"fa":["نمایش خط تشخیص", "آزمایش خواننده متن", "قاب‌ها", "آخرین خواندن", "خطای خواندن"],
"ur":["تشخیصی سطر دکھائیں", "متن پڑھنے والے کی جانچ", "فریم", "آخری پڑھت", "پڑھنے کی خرابی"],
"id":["Tampilkan baris diagnostik", "Uji pembaca teks", "Bingkai", "Bacaan terakhir", "Kesalahan baca"],
"ms":["Tunjukkan baris diagnostik", "Uji pembaca teks", "Bingkai", "Bacaan terakhir", "Ralat bacaan"],
"hi":["निदान पंक्ति दिखाएँ", "पाठ पाठक का परीक्षण करें", "फ़्रेम", "अंतिम पठन", "पठन त्रुटि"],
"bn":["নির্ণয় লাইন দেখান", "পাঠ্য পাঠক পরীক্ষা করুন", "ফ্রেম", "শেষ পাঠ", "পাঠ ত্রুটি"],
"zh-CN":["显示诊断行", "测试文本识别", "帧数", "上次读取", "读取错误"],
"ja":["診断行を表示", "テキスト読み取りをテスト", "フレーム", "前回の読み取り", "読み取りエラー"],
"ko":["진단 줄 표시", "텍스트 리더 테스트", "프레임", "마지막 읽기", "읽기 오류"],
"pl":["Pokaż wiersz diagnostyczny", "Przetestuj czytnik tekstu", "Klatki", "Ostatni odczyt", "Błąd odczytu"],
"nl":["Diagnoseregel tonen", "Tekstlezer testen", "Frames", "Laatste lezing", "Leesfout"],
"sv":["Visa diagnostikrad", "Testa textläsaren", "Bildrutor", "Senaste läsning", "Läsfel"],
"no":["Vis diagnostikklinje", "Test tekstleseren", "Bilder", "Siste lesing", "Lesefeil"],
"da":["Vis diagnosticeringslinje", "Test tekstlæseren", "Billeder", "Seneste læsning", "Læsefejl"],
"fi":["Näytä diagnostiikkarivi", "Testaa tekstinlukija", "Ruudut", "Viimeisin luku", "Lukuvirhe"],
"el":["Εμφάνιση γραμμής διαγνωστικών", "Δοκιμή αναγνώστη κειμένου", "Καρέ", "Τελευταία ανάγνωση", "Σφάλμα ανάγνωσης"],
"he":["הצג שורת אבחון", "בדוק את קורא הטקסט", "מסגרות", "קריאה אחרונה", "שגיאת קריאה"],
"th":["แสดงบรรทัดการวินิจฉัย", "ทดสอบตัวอ่านข้อความ", "เฟรม", "การอ่านล่าสุด", "ข้อผิดพลาดการอ่าน"],
"vi":["Hiện dòng chẩn đoán", "Kiểm tra trình đọc văn bản", "Khung hình", "Lần đọc cuối", "Lỗi đọc"],
"cs":["Zobrazit diagnostický řádek", "Otestovat čtečku textu", "Snímky", "Poslední čtení", "Chyba čtení"],
"ro":["Afișează linia de diagnostic", "Testează cititorul de text", "Cadre", "Ultima citire", "Eroare de citire"],
"hu":["Diagnosztikai sor megjelenítése", "Szövegolvasó tesztelése", "Kockák", "Utolsó olvasás", "Olvasási hiba"],
}


# wa_choose / wa_default / wa_ask_every_time / wa_open_failed (1.0.5: كل نسخ واتساب)
EXTRA4 = {
"ar":["اختر نسخة واتساب","واتساب الافتراضي","اسأل كل مرة","تعذّر فتح المحادثة في هذه النسخة"],
"en":["Choose WhatsApp app","Default WhatsApp","Ask every time","Could not open the chat in this app"],
"ru":["Выберите WhatsApp","WhatsApp по умолчанию","Спрашивать каждый раз","Не удалось открыть чат в этом приложении"],
"uk":["Виберіть WhatsApp","WhatsApp за замовчуванням","Питати щоразу","Не вдалося відкрити чат у цьому застосунку"],
"de":["WhatsApp-App wählen","Standard-WhatsApp","Jedes Mal fragen","Chat konnte in dieser App nicht geöffnet werden"],
"fr":["Choisir l'application WhatsApp","WhatsApp par défaut","Demander à chaque fois","Impossible d'ouvrir la discussion dans cette application"],
"es":["Elige la app de WhatsApp","WhatsApp predeterminado","Preguntar siempre","No se pudo abrir el chat en esta app"],
"it":["Scegli l'app WhatsApp","WhatsApp predefinito","Chiedi ogni volta","Impossibile aprire la chat in questa app"],
"pt":["Escolher a app WhatsApp","WhatsApp predefinido","Perguntar sempre","Não foi possível abrir a conversa nesta app"],
"tr":["WhatsApp uygulamasını seç","Varsayılan WhatsApp","Her seferinde sor","Sohbet bu uygulamada açılamadı"],
"fa":["انتخاب برنامه واتساپ","واتساپ پیش‌فرض","هر بار بپرس","گفتگو در این برنامه باز نشد"],
"ur":["واٹس ایپ ایپ منتخب کریں","ڈیفالٹ واٹس ایپ","ہر بار پوچھیں","اس ایپ میں چیٹ نہیں کھل سکی"],
"id":["Pilih aplikasi WhatsApp","WhatsApp bawaan","Tanya setiap kali","Tidak dapat membuka obrolan di aplikasi ini"],
"ms":["Pilih apl WhatsApp","WhatsApp lalai","Tanya setiap kali","Tidak dapat membuka sembang dalam apl ini"],
"hi":["WhatsApp ऐप चुनें","डिफ़ॉल्ट WhatsApp","हर बार पूछें","इस ऐप में चैट नहीं खुल सकी"],
"bn":["WhatsApp অ্যাপ বেছে নিন","ডিফল্ট WhatsApp","প্রতিবার জিজ্ঞাসা করুন","এই অ্যাপে চ্যাট খোলা যায়নি"],
"zh-CN":["选择 WhatsApp 应用","默认 WhatsApp","每次询问","无法在此应用中打开聊天"],
"ja":["WhatsAppアプリを選択","デフォルトのWhatsApp","毎回確認","このアプリでチャットを開けませんでした"],
"ko":["WhatsApp 앱 선택","기본 WhatsApp","매번 묻기","이 앱에서 채팅을 열 수 없습니다"],
"pl":["Wybierz aplikację WhatsApp","Domyślny WhatsApp","Pytaj za każdym razem","Nie udało się otworzyć czatu w tej aplikacji"],
"nl":["Kies WhatsApp-app","Standaard WhatsApp","Elke keer vragen","Kan chat in deze app niet openen"],
"sv":["Välj WhatsApp-app","Standard-WhatsApp","Fråga varje gång","Det gick inte att öppna chatten i den här appen"],
"no":["Velg WhatsApp-app","Standard WhatsApp","Spør hver gang","Kunne ikke åpne chatten i denne appen"],
"da":["Vælg WhatsApp-app","Standard WhatsApp","Spørg hver gang","Kunne ikke åbne chatten i denne app"],
"fi":["Valitse WhatsApp-sovellus","Oletus-WhatsApp","Kysy joka kerta","Keskustelua ei voitu avata tässä sovelluksessa"],
"el":["Επιλέξτε εφαρμογή WhatsApp","Προεπιλεγμένο WhatsApp","Ρωτήστε κάθε φορά","Δεν ήταν δυνατό το άνοιγμα της συνομιλίας σε αυτή την εφαρμογή"],
"he":["בחר אפליקציית WhatsApp","WhatsApp ברירת מחדל","שאל בכל פעם","לא ניתן לפתוח את הצ'אט באפליקציה זו"],
"th":["เลือกแอป WhatsApp","WhatsApp เริ่มต้น","ถามทุกครั้ง","เปิดแชทในแอปนี้ไม่ได้"],
"vi":["Chọn ứng dụng WhatsApp","WhatsApp mặc định","Hỏi mỗi lần","Không mở được cuộc trò chuyện trong ứng dụng này"],
"cs":["Vyberte aplikaci WhatsApp","Výchozí WhatsApp","Ptát se pokaždé","Chat se v této aplikaci nepodařilo otevřít"],
"ro":["Alegeți aplicația WhatsApp","WhatsApp implicit","Întrebați de fiecare dată","Nu s-a putut deschide conversația în această aplicație"],
"hu":["Válassza ki a WhatsApp-alkalmazást","Alapértelmezett WhatsApp","Kérdezzen minden alkalommal","Nem sikerült megnyitni a csevegést ebben az alkalmazásban"],
}

# about / made_by / telegram / github / link_copied / link_open_failed (1.0.6: قسم حول)
# اسم «علاء طاهري» يبقى كما هو في كل اللغات
EXTRA5 = {
"ar":["حول","صُنع هذا البرنامج بواسطة علاء طاهري","تيليجرام","GitHub","تم نسخ الرابط","تعذّر فتح الرابط"],
"en":["About","This app was made by علاء طاهري","Telegram","GitHub","Link copied","Could not open the link"],
"ru":["О программе","Это приложение создал علاء طاهري","Telegram","GitHub","Ссылка скопирована","Не удалось открыть ссылку"],
"uk":["Про застосунок","Цей застосунок створив علاء طاهري","Telegram","GitHub","Посилання скопійовано","Не вдалося відкрити посилання"],
"de":["Über","Diese App wurde von علاء طاهري erstellt","Telegram","GitHub","Link kopiert","Link konnte nicht geöffnet werden"],
"fr":["À propos","Cette application a été créée par علاء طاهري","Telegram","GitHub","Lien copié","Impossible d'ouvrir le lien"],
"es":["Acerca de","Esta aplicación fue creada por علاء طاهري","Telegram","GitHub","Enlace copiado","No se pudo abrir el enlace"],
"it":["Informazioni","Questa app è stata creata da علاء طاهري","Telegram","GitHub","Link copiato","Impossibile aprire il link"],
"pt":["Sobre","Esta aplicação foi criada por علاء طاهري","Telegram","GitHub","Link copiado","Não foi possível abrir o link"],
"tr":["Hakkında","Bu uygulama علاء طاهري tarafından yapıldı","Telegram","GitHub","Bağlantı kopyalandı","Bağlantı açılamadı"],
"fa":["درباره","این برنامه توسط علاء طاهري ساخته شده است","تلگرام","GitHub","پیوند کپی شد","پیوند باز نشد"],
"ur":["بارے میں","یہ ایپ علاء طاهري نے بنائی ہے","ٹیلیگرام","GitHub","لنک کاپی ہو گیا","لنک نہیں کھل سکا"],
"id":["Tentang","Aplikasi ini dibuat oleh علاء طاهري","Telegram","GitHub","Tautan disalin","Tidak dapat membuka tautan"],
"ms":["Perihal","Apl ini dibuat oleh علاء طاهري","Telegram","GitHub","Pautan disalin","Tidak dapat membuka pautan"],
"hi":["बारे में","यह ऐप علاء طاهري द्वारा बनाया गया है","Telegram","GitHub","लिंक कॉपी हो गया","लिंक नहीं खुल सका"],
"bn":["সম্পর্কে","এই অ্যাপটি علاء طاهري তৈরি করেছেন","Telegram","GitHub","লিংক কপি হয়েছে","লিংক খোলা যায়নি"],
"zh-CN":["关于","此应用由 علاء طاهري 制作","Telegram","GitHub","链接已复制","无法打开链接"],
"ja":["このアプリについて","このアプリは علاء طاهري によって作られました","Telegram","GitHub","リンクをコピーしました","リンクを開けませんでした"],
"ko":["정보","이 앱은 علاء طاهري 가 만들었습니다","Telegram","GitHub","링크가 복사되었습니다","링크를 열 수 없습니다"],
"pl":["O aplikacji","Tę aplikację stworzył علاء طاهري","Telegram","GitHub","Link skopiowany","Nie udało się otworzyć linku"],
"nl":["Over","Deze app is gemaakt door علاء طاهري","Telegram","GitHub","Link gekopieerd","Kan de link niet openen"],
"sv":["Om","Den här appen skapades av علاء طاهري","Telegram","GitHub","Länken kopierad","Det gick inte att öppna länken"],
"no":["Om","Denne appen ble laget av علاء طاهري","Telegram","GitHub","Lenke kopiert","Kunne ikke åpne lenken"],
"da":["Om","Denne app er lavet af علاء طاهري","Telegram","GitHub","Link kopieret","Kunne ikke åbne linket"],
"fi":["Tietoja","Tämän sovelluksen teki علاء طاهري","Telegram","GitHub","Linkki kopioitu","Linkkiä ei voitu avata"],
"el":["Σχετικά","Αυτή η εφαρμογή δημιουργήθηκε από τον علاء طاهري","Telegram","GitHub","Ο σύνδεσμος αντιγράφηκε","Δεν ήταν δυνατό το άνοιγμα του συνδέσμου"],
"he":["אודות","אפליקציה זו נוצרה על ידי علاء طاهري","Telegram","GitHub","הקישור הועתק","לא ניתן לפתוח את הקישור"],
"th":["เกี่ยวกับ","แอปนี้สร้างโดย علاء طاهري","Telegram","GitHub","คัดลอกลิงก์แล้ว","เปิดลิงก์ไม่ได้"],
"vi":["Giới thiệu","Ứng dụng này được tạo bởi علاء طاهري","Telegram","GitHub","Đã sao chép liên kết","Không mở được liên kết"],
"cs":["O aplikaci","Tuto aplikaci vytvořil علاء طاهري","Telegram","GitHub","Odkaz zkopírován","Odkaz se nepodařilo otevřít"],
"ro":["Despre","Această aplicație a fost creată de علاء طاهري","Telegram","GitHub","Link copiat","Nu s-a putut deschide linkul"],
"hu":["Névjegy","Ezt az alkalmazást علاء طاهري készítette","Telegram","GitHub","Link másolva","A linket nem sikerült megnyitni"],
}

# compare_invoice / uncertain_digit / tap_digit_fix / show_number_image
# (1.0.7: صورة الرقم مكبّرة + خانات ملونة + تصويت قراءات)
EXTRA6 = {
"ar":["قارن مع الفاتورة:","خانة حمراء = اختلفت عليها القراءات، راجعها","اضغط خانة لتصحيحها","إظهار صورة الرقم مكبّرة"],
"en":["Compare with the invoice:","Red digit = readings disagreed, check it","Tap a digit to fix it","Show enlarged number image"],
"ru":["Сравните со счётом:","Красная цифра = чтения разошлись, проверьте","Нажмите цифру, чтобы исправить","Показывать увеличенное изображение номера"],
"uk":["Порівняйте з рахунком:","Червона цифра = читання розійшлися, перевірте","Натисніть цифру, щоб виправити","Показувати збільшене зображення номера"],
"de":["Mit der Rechnung vergleichen:","Rote Ziffer = Lesungen uneinig, prüfen","Ziffer antippen zum Korrigieren","Vergrößertes Nummernbild anzeigen"],
"fr":["Comparez avec la facture :","Chiffre rouge = lectures différentes, vérifiez","Touchez un chiffre pour le corriger","Afficher l'image agrandie du numéro"],
"es":["Compara con la factura:","Dígito rojo = lecturas distintas, revísalo","Toca un dígito para corregirlo","Mostrar imagen ampliada del número"],
"it":["Confronta con la fattura:","Cifra rossa = letture diverse, controllala","Tocca una cifra per correggerla","Mostra immagine ingrandita del numero"],
"pt":["Compare com a fatura:","Dígito vermelho = leituras diferentes, confira","Toque num dígito para corrigir","Mostrar imagem ampliada do número"],
"tr":["Faturayla karşılaştırın:","Kırmızı rakam = okumalar farklı, kontrol edin","Düzeltmek için rakama dokunun","Büyütülmüş numara görüntüsünü göster"],
"fa":["با فاکتور مقایسه کنید:","رقم قرمز = خوانش‌ها متفاوت بود، بررسی کنید","برای اصلاح روی رقم بزنید","نمایش تصویر بزرگ‌شدهٔ شماره"],
"ur":["رسید سے موازنہ کریں:","سرخ ہندسہ = قراءتیں مختلف تھیں، جانچیں","درست کرنے کے لیے ہندسے پر دبائیں","نمبر کی بڑی تصویر دکھائیں"],
"id":["Bandingkan dengan faktur:","Angka merah = bacaan berbeda, periksa","Ketuk angka untuk memperbaikinya","Tampilkan gambar nomor diperbesar"],
"ms":["Bandingkan dengan invois:","Digit merah = bacaan berbeza, semak","Ketik digit untuk membetulkannya","Tunjuk imej nombor dibesarkan"],
"hi":["चालान से मिलान करें:","लाल अंक = रीडिंग अलग-अलग थीं, जाँचें","सुधारने के लिए अंक पर टैप करें","नंबर की बड़ी छवि दिखाएँ"],
"bn":["চালানের সঙ্গে মেলান:","লাল অঙ্ক = পাঠ ভিন্ন ছিল, যাচাই করুন","সংশোধন করতে অঙ্কে চাপ দিন","নম্বরের বড় ছবি দেখান"],
"zh-CN":["与发票对照：","红色数字 = 多次读取不一致，请核对","点按数字进行修正","显示放大的号码图片"],
"ja":["請求書と照合：","赤い数字＝読み取りが一致しません。確認してください","数字をタップして修正","拡大した番号画像を表示"],
"ko":["송장과 비교:","빨간 숫자 = 판독이 서로 달랐습니다. 확인하세요","숫자를 눌러 수정","확대된 번호 이미지 표시"],
"pl":["Porównaj z fakturą:","Czerwona cyfra = odczyty się różniły, sprawdź","Dotknij cyfry, aby ją poprawić","Pokaż powiększony obraz numeru"],
"nl":["Vergelijk met de factuur:","Rood cijfer = metingen verschilden, controleer","Tik op een cijfer om het te corrigeren","Vergrote afbeelding van nummer tonen"],
"sv":["Jämför med fakturan:","Röd siffra = avläsningarna skilde sig, kontrollera","Tryck på en siffra för att rätta den","Visa förstorad bild av numret"],
"no":["Sammenlign med fakturaen:","Rødt siffer = avlesningene var ulike, sjekk","Trykk på et siffer for å rette det","Vis forstørret bilde av nummeret"],
"da":["Sammenlign med fakturaen:","Rødt ciffer = aflæsningerne var forskellige, tjek","Tryk på et ciffer for at rette det","Vis forstørret billede af nummeret"],
"fi":["Vertaa laskuun:","Punainen numero = lukemat erosivat, tarkista","Napauta numeroa korjataksesi sen","Näytä suurennettu kuva numerosta"],
"el":["Συγκρίνετε με το τιμολόγιο:","Κόκκινο ψηφίο = οι αναγνώσεις διέφεραν, ελέγξτε","Πατήστε ένα ψηφίο για διόρθωση","Εμφάνιση μεγεθυμένης εικόνας αριθμού"],
"he":["השוו לחשבונית:","ספרה אדומה = הקריאות נבדלו, בדקו","הקישו על ספרה לתיקון","הצגת תמונה מוגדלת של המספר"],
"th":["เทียบกับใบแจ้งหนี้:","ตัวเลขสีแดง = การอ่านไม่ตรงกัน โปรดตรวจ","แตะตัวเลขเพื่อแก้ไข","แสดงภาพหมายเลขแบบขยาย"],
"vi":["So với hóa đơn:","Chữ số đỏ = các lần đọc khác nhau, hãy kiểm tra","Chạm vào chữ số để sửa","Hiển thị ảnh số phóng to"],
"cs":["Porovnejte s fakturou:","Červená číslice = čtení se lišila, zkontrolujte","Klepnutím na číslici ji opravíte","Zobrazit zvětšený obrázek čísla"],
"ro":["Comparați cu factura:","Cifră roșie = citirile au diferit, verificați","Atingeți o cifră pentru a o corecta","Afișează imaginea mărită a numărului"],
"hu":["Hasonlítsa össze a számlával:","Piros számjegy = az olvasások eltértek, ellenőrizze","Koppintson egy számjegyre a javításhoz","Nagyított számkép megjelenítése"],
}

# open_mode / open_restore / open_new_scan / clear_last / last_cleared /
# open_mode / open_restore / open_new_scan / clear_last / last_cleared
# (1.0.8: رجوع الجوال واستعادة آخر فاتورة واحدة)
EXTRA7 = {
"ar":["عند فتح البرنامج", "استعادة آخر فاتورة", "مسح جديد مباشرة", "مسح آخر فاتورة محفوظة", "حُذفت آخر فاتورة محفوظة"],
"en":["When the app opens", "Restore last invoice", "New scan right away", "Delete saved last invoice", "Saved last invoice deleted"],
"ru":["При открытии приложения", "Восстановить последний чек", "Сразу новое сканирование", "Удалить сохранённый последний чек", "Сохранённый последний чек удалён"],
"uk":["Під час відкриття застосунку", "Відновити останній чек", "Одразу нове сканування", "Видалити збережений останній чек", "Збережений останній чек видалено"],
"de":["Beim Öffnen der App", "Letzte Rechnung wiederherstellen", "Sofort neu scannen", "Gespeicherte letzte Rechnung löschen", "Gespeicherte letzte Rechnung gelöscht"],
"fr":["À l'ouverture de l'application", "Restaurer la dernière facture", "Nouveau scan immédiat", "Supprimer la dernière facture enregistrée", "Dernière facture enregistrée supprimée"],
"es":["Al abrir la app", "Restaurar la última factura", "Escaneo nuevo al instante", "Borrar la última factura guardada", "Última factura guardada borrada"],
"it":["All'apertura dell'app", "Ripristina l'ultima fattura", "Nuova scansione subito", "Elimina l'ultima fattura salvata", "Ultima fattura salvata eliminata"],
"pt":["Ao abrir a app", "Restaurar a última fatura", "Nova leitura de imediato", "Apagar a última fatura guardada", "Última fatura guardada apagada"],
"tr":["Uygulama açıldığında", "Son faturayı geri getir", "Hemen yeni tarama", "Kaydedilen son faturayı sil", "Kaydedilen son fatura silindi"],
"fa":["هنگام باز شدن برنامه", "بازیابی آخرین فاکتور", "اسکن جدید فوری", "حذف آخرین فاکتور ذخیره‌شده", "آخرین فاکتور ذخیره‌شده حذف شد"],
"ur":["ایپ کھلنے پر", "آخری رسید بحال کریں", "فوراً نئی اسکین", "محفوظ آخری رسید حذف کریں", "محفوظ آخری رسید حذف ہو گئی"],
"id":["Saat aplikasi dibuka", "Pulihkan faktur terakhir", "Pindai baru langsung", "Hapus faktur terakhir tersimpan", "Faktur terakhir tersimpan dihapus"],
"ms":["Apabila apl dibuka", "Pulihkan invois terakhir", "Imbasan baharu serta-merta", "Padam invois terakhir disimpan", "Invois terakhir disimpan dipadam"],
"hi":["ऐप खुलने पर", "अंतिम चालान पुनर्स्थापित करें", "तुरंत नया स्कैन", "सहेजा अंतिम चालान हटाएँ", "सहेजा अंतिम चालान हटाया गया"],
"bn":["অ্যাপ খুললে", "শেষ চালান ফিরিয়ে আনুন", "সঙ্গে সঙ্গে নতুন স্ক্যান", "সংরক্ষিত শেষ চালান মুছুন", "সংরক্ষিত শেষ চালান মোছা হয়েছে"],
"zh-CN":["应用打开时", "恢复上一张发票", "立即新扫描", "删除已保存的上一张发票", "已删除保存的上一张发票"],
"ja":["アプリを開いたとき", "最後の請求書を復元", "すぐに新規スキャン", "保存した最後の請求書を削除", "保存した最後の請求書を削除しました"],
"ko":["앱을 열 때", "마지막 송장 복원", "바로 새 스캔", "저장된 마지막 송장 삭제", "저장된 마지막 송장이 삭제되었습니다"],
"pl":["Po otwarciu aplikacji", "Przywróć ostatnią fakturę", "Od razu nowe skanowanie", "Usuń zapisaną ostatnią fakturę", "Zapisana ostatnia faktura usunięta"],
"nl":["Bij het openen van de app", "Laatste factuur herstellen", "Direct nieuwe scan", "Opgeslagen laatste factuur verwijderen", "Opgeslagen laatste factuur verwijderd"],
"sv":["När appen öppnas", "Återställ senaste fakturan", "Ny skanning direkt", "Ta bort sparad senaste faktura", "Sparad senaste faktura borttagen"],
"no":["Når appen åpnes", "Gjenopprett siste faktura", "Ny skanning med en gang", "Slett lagret siste faktura", "Lagret siste faktura slettet"],
"da":["Når appen åbnes", "Gendan sidste faktura", "Ny scanning med det samme", "Slet gemt sidste faktura", "Gemt sidste faktura slettet"],
"fi":["Sovellusta avattaessa", "Palauta viimeisin lasku", "Uusi skannaus heti", "Poista tallennettu viimeisin lasku", "Tallennettu viimeisin lasku poistettu"],
"el":["Κατά το άνοιγμα της εφαρμογής", "Επαναφορά τελευταίου τιμολογίου", "Νέα σάρωση αμέσως", "Διαγραφή αποθηκευμένου τελευταίου τιμολογίου", "Το αποθηκευμένο τελευταίο τιμολόγιο διαγράφηκε"],
"he":["בעת פתיחת האפליקציה", "שחזור החשבונית האחרונה", "סריקה חדשה מיד", "מחיקת החשבונית האחרונה השמורה", "החשבונית האחרונה השמורה נמחקה"],
"th":["เมื่อเปิดแอป", "คืนค่าใบแจ้งหนี้ล่าสุด", "สแกนใหม่ทันที", "ลบใบแจ้งหนี้ล่าสุดที่บันทึกไว้", "ลบใบแจ้งหนี้ล่าสุดที่บันทึกไว้แล้ว"],
"vi":["Khi mở ứng dụng", "Khôi phục hóa đơn cuối", "Quét mới ngay", "Xóa hóa đơn cuối đã lưu", "Đã xóa hóa đơn cuối đã lưu"],
"cs":["Při otevření aplikace", "Obnovit poslední fakturu", "Hned nové skenování", "Smazat uloženou poslední fakturu", "Uložená poslední faktura smazána"],
"ro":["La deschiderea aplicației", "Restaurează ultima factură", "Scanare nouă imediat", "Șterge ultima factură salvată", "Ultima factură salvată a fost ștearsă"],
"hu":["Az alkalmazás megnyitásakor", "Utolsó számla visszaállítása", "Azonnal új beolvasás", "Mentett utolsó számla törlése", "Mentett utolsó számla törölve"],
}

# history / history_search / history_empty / shown_only / copied_badge /
# source_camera / source_gallery / source_manual / delete_entry /
# delete_entry_confirm / clear_history / clear_history_confirm /
# history_cleared / export_history / entry_deleted
# (1.0.9: سجل الأرقام المعروضة وشارات الاتصال/الواتساب، الحفظ إجباري
# دائمًا بطلب أبو عيشه دون خيار إيقاف، والحذف يدوي فقط)
EXTRA8 = {
"ar":["السجل", "ابحث برقم أو جزء منه", "لا أرقام في السجل بعد", "عُرض فقط", "نُسخ", "كاميرا", "معرض", "يدوي", "حذف القيد", "حذف هذا القيد من السجل؟", "مسح السجل كاملًا", "مسح كل قيود السجل؟ لا يمكن التراجع", "مُسح السجل", "تصدير السجل", "حُذف القيد"],
"en":["History", "Search by number or part of it", "No numbers in history yet", "Shown only", "Copied", "Camera", "Gallery", "Manual", "Delete entry", "Delete this entry from history?", "Clear whole history", "Clear all history entries? This cannot be undone", "History cleared", "Export history", "Entry deleted"],
"ru":["История", "Поиск по номеру или его части", "В истории пока нет номеров", "Только показан", "Скопирован", "Камера", "Галерея", "Вручную", "Удалить запись", "Удалить эту запись из истории?", "Очистить всю историю", "Очистить все записи истории? Отменить нельзя", "История очищена", "Экспорт истории", "Запись удалена"],
"uk":["Історія", "Пошук за номером або його частиною", "В історії ще немає номерів", "Лише показано", "Скопійовано", "Камера", "Галерея", "Вручну", "Видалити запис", "Видалити цей запис з історії?", "Очистити всю історію", "Очистити всі записи історії? Скасувати не можна", "Історію очищено", "Експорт історії", "Запис видалено"],
"de":["Verlauf", "Nach Nummer oder Teil suchen", "Noch keine Nummern im Verlauf", "Nur angezeigt", "Kopiert", "Kamera", "Galerie", "Manuell", "Eintrag löschen", "Diesen Eintrag aus dem Verlauf löschen?", "Gesamten Verlauf löschen", "Alle Verlaufseinträge löschen? Nicht rückgängig zu machen", "Verlauf gelöscht", "Verlauf exportieren", "Eintrag gelöscht"],
"fr":["Historique", "Rechercher un numéro ou une partie", "Aucun numéro dans l'historique", "Affiché seulement", "Copié", "Appareil photo", "Galerie", "Manuel", "Supprimer l'entrée", "Supprimer cette entrée de l'historique ?", "Effacer tout l'historique", "Effacer toutes les entrées ? Irréversible", "Historique effacé", "Exporter l'historique", "Entrée supprimée"],
"es":["Historial", "Buscar por número o parte de él", "Aún no hay números en el historial", "Solo mostrado", "Copiado", "Cámara", "Galería", "Manual", "Borrar entrada", "¿Borrar esta entrada del historial?", "Borrar todo el historial", "¿Borrar todas las entradas? No se puede deshacer", "Historial borrado", "Exportar historial", "Entrada borrada"],
"it":["Cronologia", "Cerca per numero o parte di esso", "Nessun numero in cronologia", "Solo mostrato", "Copiato", "Fotocamera", "Galleria", "Manuale", "Elimina voce", "Eliminare questa voce dalla cronologia?", "Cancella tutta la cronologia", "Cancellare tutte le voci? Non annullabile", "Cronologia cancellata", "Esporta cronologia", "Voce eliminata"],
"pt":["Histórico", "Pesquisar por número ou parte dele", "Ainda sem números no histórico", "Apenas mostrado", "Copiado", "Câmara", "Galeria", "Manual", "Apagar registo", "Apagar este registo do histórico?", "Limpar todo o histórico", "Limpar todos os registos? Não pode ser anulado", "Histórico limpo", "Exportar histórico", "Registo apagado"],
"tr":["Geçmiş", "Numara veya parçasıyla ara", "Geçmişte henüz numara yok", "Yalnızca gösterildi", "Kopyalandı", "Kamera", "Galeri", "Elle", "Kaydı sil", "Bu kayıt geçmişten silinsin mi?", "Tüm geçmişi temizle", "Tüm geçmiş kayıtları silinsin mi? Geri alınamaz", "Geçmiş temizlendi", "Geçmişi dışa aktar", "Kayıt silindi"],
"fa":["سابقه", "جستجو با شماره یا بخشی از آن", "هنوز شماره‌ای در سابقه نیست", "فقط نمایش داده شد", "کپی شد", "دوربین", "گالری", "دستی", "حذف مورد", "این مورد از سابقه حذف شود؟", "پاک کردن کل سابقه", "همه موارد سابقه پاک شود؟ قابل بازگشت نیست", "سابقه پاک شد", "برون‌بری سابقه", "مورد حذف شد"],
"ur":["تاریخچہ", "نمبر یا اس کے حصے سے تلاش کریں", "تاریخچے میں ابھی کوئی نمبر نہیں", "صرف دکھایا گیا", "کاپی ہوا", "کیمرہ", "گیلری", "دستی", "اندراج حذف کریں", "یہ اندراج تاریخچے سے حذف کریں؟", "پورا تاریخچہ صاف کریں", "تاریخچے کے تمام اندراجات صاف کریں؟ واپس نہیں ہو سکتا", "تاریخچہ صاف ہو گیا", "تاریخچہ برآمد کریں", "اندراج حذف ہو گیا"],
"id":["Riwayat", "Cari berdasarkan nomor atau sebagiannya", "Belum ada nomor di riwayat", "Hanya ditampilkan", "Disalin", "Kamera", "Galeri", "Manual", "Hapus entri", "Hapus entri ini dari riwayat?", "Hapus seluruh riwayat", "Hapus semua entri riwayat? Tidak dapat dibatalkan", "Riwayat dihapus", "Ekspor riwayat", "Entri dihapus"],
"ms":["Sejarah", "Cari mengikut nombor atau sebahagiannya", "Tiada nombor dalam sejarah lagi", "Hanya ditunjukkan", "Disalin", "Kamera", "Galeri", "Manual", "Padam entri", "Padam entri ini daripada sejarah?", "Kosongkan seluruh sejarah", "Kosongkan semua entri sejarah? Tidak boleh dibatalkan", "Sejarah dikosongkan", "Eksport sejarah", "Entri dipadam"],
"hi":["इतिहास", "नंबर या उसके हिस्से से खोजें", "इतिहास में अभी कोई नंबर नहीं", "केवल दिखाया गया", "कॉपी हुआ", "कैमरा", "गैलरी", "मैन्युअल", "प्रविष्टि हटाएँ", "यह प्रविष्टि इतिहास से हटाएँ?", "पूरा इतिहास साफ़ करें", "इतिहास की सभी प्रविष्टियाँ साफ़ करें? वापस नहीं होगा", "इतिहास साफ़ हुआ", "इतिहास निर्यात करें", "प्रविष्टि हटाई गई"],
"bn":["ইতিহাস", "নম্বর বা তার অংশ দিয়ে খুঁজুন", "ইতিহাসে এখনো কোনো নম্বর নেই", "শুধু দেখানো হয়েছে", "কপি হয়েছে", "ক্যামেরা", "গ্যালারি", "ম্যানুয়াল", "এন্ট্রি মুছুন", "এই এন্ট্রি ইতিহাস থেকে মুছবেন?", "পুরো ইতিহাস মুছুন", "ইতিহাসের সব এন্ট্রি মুছবেন? ফেরানো যাবে না", "ইতিহাস মোছা হয়েছে", "ইতিহাস রপ্তানি করুন", "এন্ট্রি মোছা হয়েছে"],
"zh-CN":["历史记录", "按号码或其一部分搜索", "历史记录中还没有号码", "仅显示", "已复制", "相机", "相册", "手动", "删除条目", "从历史记录中删除此条目？", "清除全部历史记录", "清除所有历史条目？无法撤销", "历史记录已清除", "导出历史记录", "条目已删除"],
"ja":["履歴", "番号またはその一部で検索", "履歴に番号はまだありません", "表示のみ", "コピー済み", "カメラ", "ギャラリー", "手動", "項目を削除", "この項目を履歴から削除しますか？", "履歴をすべて消去", "履歴の全項目を消去しますか？元に戻せません", "履歴を消去しました", "履歴をエクスポート", "項目を削除しました"],
"ko":["기록", "번호 또는 일부로 검색", "기록에 아직 번호가 없습니다", "표시만 됨", "복사됨", "카메라", "갤러리", "수동", "항목 삭제", "이 항목을 기록에서 삭제할까요?", "전체 기록 지우기", "모든 기록 항목을 지울까요? 되돌릴 수 없습니다", "기록이 지워졌습니다", "기록 내보내기", "항목이 삭제되었습니다"],
"pl":["Historia", "Szukaj po numerze lub jego części", "Brak numerów w historii", "Tylko wyświetlony", "Skopiowano", "Aparat", "Galeria", "Ręcznie", "Usuń wpis", "Usunąć ten wpis z historii?", "Wyczyść całą historię", "Wyczyścić wszystkie wpisy historii? Nie można cofnąć", "Historia wyczyszczona", "Eksportuj historię", "Wpis usunięty"],
"nl":["Geschiedenis", "Zoek op nummer of een deel ervan", "Nog geen nummers in geschiedenis", "Alleen getoond", "Gekopieerd", "Camera", "Galerij", "Handmatig", "Item verwijderen", "Dit item uit geschiedenis verwijderen?", "Hele geschiedenis wissen", "Alle geschiedenisitems wissen? Kan niet ongedaan worden gemaakt", "Geschiedenis gewist", "Geschiedenis exporteren", "Item verwijderd"],
"sv":["Historik", "Sök på nummer eller del av det", "Inga nummer i historiken än", "Endast visad", "Kopierad", "Kamera", "Galleri", "Manuellt", "Ta bort post", "Ta bort den här posten från historiken?", "Rensa hela historiken", "Rensa alla historikposter? Kan inte ångras", "Historiken rensad", "Exportera historik", "Posten borttagen"],
"no":["Historikk", "Søk på nummer eller del av det", "Ingen numre i historikken ennå", "Bare vist", "Kopiert", "Kamera", "Galleri", "Manuelt", "Slett oppføring", "Slette denne oppføringen fra historikken?", "Tøm hele historikken", "Tømme alle historikkoppføringer? Kan ikke angres", "Historikken tømt", "Eksporter historikk", "Oppføringen slettet"],
"da":["Historik", "Søg på nummer eller en del af det", "Ingen numre i historikken endnu", "Kun vist", "Kopieret", "Kamera", "Galleri", "Manuelt", "Slet post", "Slet denne post fra historikken?", "Ryd hele historikken", "Ryd alle historikposter? Kan ikke fortrydes", "Historikken ryddet", "Eksportér historik", "Posten slettet"],
"fi":["Historia", "Hae numerolla tai sen osalla", "Historiassa ei vielä numeroita", "Vain näytetty", "Kopioitu", "Kamera", "Galleria", "Manuaalinen", "Poista merkintä", "Poistetaanko tämä merkintä historiasta?", "Tyhjennä koko historia", "Tyhjennetäänkö kaikki historian merkinnät? Ei voi perua", "Historia tyhjennetty", "Vie historia", "Merkintä poistettu"],
"el":["Ιστορικό", "Αναζήτηση με αριθμό ή μέρος του", "Δεν υπάρχουν ακόμη αριθμοί στο ιστορικό", "Μόνο εμφανίστηκε", "Αντιγράφηκε", "Κάμερα", "Συλλογή", "Χειροκίνητα", "Διαγραφή εγγραφής", "Διαγραφή αυτής της εγγραφής από το ιστορικό;", "Εκκαθάριση όλου του ιστορικού", "Εκκαθάριση όλων των εγγραφών; Δεν αναιρείται", "Το ιστορικό εκκαθαρίστηκε", "Εξαγωγή ιστορικού", "Η εγγραφή διαγράφηκε"],
"he":["היסטוריה", "חיפוש לפי מספר או חלק ממנו", "אין עדיין מספרים בהיסטוריה", "הוצג בלבד", "הועתק", "מצלמה", "גלריה", "ידני", "מחיקת רשומה", "למחוק רשומה זו מההיסטוריה?", "מחיקת כל ההיסטוריה", "למחוק את כל רשומות ההיסטוריה? אי אפשר לבטל", "ההיסטוריה נמחקה", "ייצוא היסטוריה", "הרשומה נמחקה"],
"th":["ประวัติ", "ค้นหาด้วยหมายเลขหรือบางส่วน", "ยังไม่มีหมายเลขในประวัติ", "แสดงเท่านั้น", "คัดลอกแล้ว", "กล้อง", "แกลเลอรี", "ป้อนเอง", "ลบรายการ", "ลบรายการนี้ออกจากประวัติ?", "ล้างประวัติทั้งหมด", "ล้างรายการประวัติทั้งหมด? ย้อนกลับไม่ได้", "ล้างประวัติแล้ว", "ส่งออกประวัติ", "ลบรายการแล้ว"],
"vi":["Lịch sử", "Tìm theo số hoặc một phần của số", "Chưa có số nào trong lịch sử", "Chỉ hiển thị", "Đã sao chép", "Máy ảnh", "Thư viện", "Nhập tay", "Xóa mục", "Xóa mục này khỏi lịch sử?", "Xóa toàn bộ lịch sử", "Xóa mọi mục lịch sử? Không thể hoàn tác", "Đã xóa lịch sử", "Xuất lịch sử", "Đã xóa mục"],
"cs":["Historie", "Hledat podle čísla nebo jeho části", "V historii zatím žádná čísla", "Pouze zobrazeno", "Zkopírováno", "Fotoaparát", "Galerie", "Ručně", "Smazat záznam", "Smazat tento záznam z historie?", "Vymazat celou historii", "Vymazat všechny záznamy historie? Nelze vrátit", "Historie vymazána", "Exportovat historii", "Záznam smazán"],
"ro":["Istoric", "Căutați după număr sau o parte a lui", "Încă niciun număr în istoric", "Doar afișat", "Copiat", "Cameră", "Galerie", "Manual", "Șterge înregistrarea", "Ștergeți această înregistrare din istoric?", "Șterge tot istoricul", "Ștergeți toate înregistrările? Nu se poate anula", "Istoric șters", "Exportă istoricul", "Înregistrare ștearsă"],
"hu":["Előzmények", "Keresés szám vagy része alapján", "Még nincs szám az előzményekben", "Csak megjelenítve", "Másolva", "Kamera", "Galéria", "Kézi", "Bejegyzés törlése", "Törli ezt a bejegyzést az előzményekből?", "Teljes előzmény törlése", "Törli az összes előzménybejegyzést? Nem vonható vissza", "Előzmények törölve", "Előzmények exportálása", "Bejegyzés törölve"],
}


# check_updates / checking_updates / up_to_date / update_check_failed /
# update_available / new_version / download_update / later /
# update_mandatory_note / export_data / import_data / data_desc /
# export_done / export_failed / import_confirm / import_done / import_failed
# (1.1.0: فحص تحديث GitHub الإجباري وتصدير/استيراد البيانات)
EXTRA9 = {
"ar":["فحص التحديثات","جارٍ فحص التحديثات…","البرنامج محدّث، لا يوجد إصدار أحدث","تعذّر فحص التحديثات، تحقق من الاتصال","يوجد تحديث جديد","الإصدار الجديد","تحميل التحديث","لاحقًا","هذا التحديث إجباري، حدّث البرنامج للمتابعة","تصدير البيانات","استيراد البيانات","حفظ جملتك وإعداداتك وبياناتك في ملف واحد أو استعادتها منه","تم تصدير البيانات","تعذّر تصدير البيانات","استيراد البيانات سيستبدل جملتك وإعداداتك وبياناتك الحالية. متابعة؟","تم استيراد البيانات","تعذّر استيراد البيانات، تأكد أن الملف صحيح"],
"en":["Check for updates","Checking for updates…","The app is up to date, no newer version","Could not check for updates, check your connection","A new update is available","New version","Download update","Later","This update is mandatory, update the app to continue","Export data","Import data","Save your message, settings and data to one file, or restore them from it","Data exported","Could not export data","Importing will replace your current message, settings and data. Continue?","Data imported","Could not import data, make sure the file is valid"],
"ru":["Проверить обновления","Проверка обновлений…","Приложение обновлено, новой версии нет","Не удалось проверить обновления, проверьте соединение","Доступно новое обновление","Новая версия","Скачать обновление","Позже","Это обновление обязательно, обновите приложение, чтобы продолжить","Экспорт данных","Импорт данных","Сохраните сообщение, настройки и данные в один файл или восстановите из него","Данные экспортированы","Не удалось экспортировать данные","Импорт заменит текущее сообщение, настройки и данные. Продолжить?","Данные импортированы","Не удалось импортировать данные, проверьте файл"],
"uk":["Перевірити оновлення","Перевірка оновлень…","Застосунок оновлено, новішої версії немає","Не вдалося перевірити оновлення, перевірте з'єднання","Доступне нове оновлення","Нова версія","Завантажити оновлення","Пізніше","Це оновлення обов'язкове, оновіть застосунок, щоб продовжити","Експорт даних","Імпорт даних","Збережіть повідомлення, налаштування й дані в один файл або відновіть із нього","Дані експортовано","Не вдалося експортувати дані","Імпорт замінить поточне повідомлення, налаштування й дані. Продовжити?","Дані імпортовано","Не вдалося імпортувати дані, перевірте файл"],
"de":["Nach Updates suchen","Suche nach Updates…","Die App ist aktuell, keine neuere Version","Updates konnten nicht geprüft werden, Verbindung prüfen","Ein neues Update ist verfügbar","Neue Version","Update herunterladen","Später","Dieses Update ist Pflicht, aktualisieren Sie die App, um fortzufahren","Daten exportieren","Daten importieren","Nachricht, Einstellungen und Daten in einer Datei speichern oder daraus wiederherstellen","Daten exportiert","Daten konnten nicht exportiert werden","Der Import ersetzt aktuelle Nachricht, Einstellungen und Daten. Fortfahren?","Daten importiert","Daten konnten nicht importiert werden, Datei prüfen"],
"fr":["Rechercher des mises à jour","Recherche de mises à jour…","L'application est à jour, aucune version plus récente","Impossible de vérifier les mises à jour, vérifiez la connexion","Une nouvelle mise à jour est disponible","Nouvelle version","Télécharger la mise à jour","Plus tard","Cette mise à jour est obligatoire, mettez l'application à jour pour continuer","Exporter les données","Importer les données","Enregistrez votre message, vos réglages et vos données dans un fichier, ou restaurez-les","Données exportées","Impossible d'exporter les données","L'import remplacera votre message, vos réglages et vos données actuels. Continuer ?","Données importées","Impossible d'importer les données, vérifiez le fichier"],
"es":["Buscar actualizaciones","Buscando actualizaciones…","La app está actualizada, no hay versión más nueva","No se pudo buscar actualizaciones, revisa tu conexión","Hay una nueva actualización disponible","Nueva versión","Descargar actualización","Más tarde","Esta actualización es obligatoria, actualiza la app para continuar","Exportar datos","Importar datos","Guarda tu mensaje, ajustes y datos en un archivo, o restáuralos desde él","Datos exportados","No se pudieron exportar los datos","La importación reemplazará tu mensaje, ajustes y datos actuales. ¿Continuar?","Datos importados","No se pudieron importar los datos, verifica el archivo"],
"it":["Controlla aggiornamenti","Controllo aggiornamenti…","L'app è aggiornata, nessuna versione più recente","Impossibile controllare gli aggiornamenti, verifica la connessione","È disponibile un nuovo aggiornamento","Nuova versione","Scarica aggiornamento","Più tardi","Questo aggiornamento è obbligatorio, aggiorna l'app per continuare","Esporta dati","Importa dati","Salva messaggio, impostazioni e dati in un file, o ripristinali da esso","Dati esportati","Impossibile esportare i dati","L'importazione sostituirà messaggio, impostazioni e dati attuali. Continuare?","Dati importati","Impossibile importare i dati, verifica il file"],
"pt":["Procurar atualizações","A procurar atualizações…","A app está atualizada, sem versão mais recente","Não foi possível procurar atualizações, verifique a ligação","Há uma nova atualização disponível","Nova versão","Transferir atualização","Mais tarde","Esta atualização é obrigatória, atualize a app para continuar","Exportar dados","Importar dados","Guarde a sua mensagem, definições e dados num ficheiro, ou restaure-os dele","Dados exportados","Não foi possível exportar os dados","A importação substituirá a mensagem, definições e dados atuais. Continuar?","Dados importados","Não foi possível importar os dados, verifique o ficheiro"],
"tr":["Güncellemeleri denetle","Güncellemeler denetleniyor…","Uygulama güncel, daha yeni sürüm yok","Güncellemeler denetlenemedi, bağlantınızı kontrol edin","Yeni bir güncelleme var","Yeni sürüm","Güncellemeyi indir","Sonra","Bu güncelleme zorunludur, devam etmek için uygulamayı güncelleyin","Verileri dışa aktar","Verileri içe aktar","Mesajınızı, ayarlarınızı ve verilerinizi tek dosyaya kaydedin veya ondan geri yükleyin","Veriler dışa aktarıldı","Veriler dışa aktarılamadı","İçe aktarma, geçerli mesajınızı, ayarlarınızı ve verilerinizi değiştirecek. Devam?","Veriler içe aktarıldı","Veriler içe aktarılamadı, dosyayı kontrol edin"],
"fa":["بررسی به‌روزرسانی‌ها","در حال بررسی به‌روزرسانی‌ها…","برنامه به‌روز است، نسخه جدیدتری نیست","بررسی به‌روزرسانی ممکن نشد، اتصال را بررسی کنید","به‌روزرسانی جدیدی موجود است","نسخه جدید","دانلود به‌روزرسانی","بعداً","این به‌روزرسانی اجباری است، برای ادامه برنامه را به‌روز کنید","برون‌بری داده‌ها","درون‌بری داده‌ها","پیام، تنظیمات و داده‌هایتان را در یک فایل ذخیره کنید یا از آن بازگردانید","داده‌ها برون‌بری شد","برون‌بری داده‌ها ممکن نشد","درون‌بری پیام، تنظیمات و داده‌های فعلی را جایگزین می‌کند. ادامه؟","داده‌ها درون‌بری شد","درون‌بری داده‌ها ممکن نشد، فایل را بررسی کنید"],
"ur":["اپڈیٹس چیک کریں","اپڈیٹس چیک ہو رہی ہیں…","ایپ اپ ٹو ڈیٹ ہے، کوئی نیا ورژن نہیں","اپڈیٹس چیک نہیں ہو سکیں، کنکشن دیکھیں","نیا اپڈیٹ دستیاب ہے","نیا ورژن","اپڈیٹ ڈاؤن لوڈ کریں","بعد میں","یہ اپڈیٹ لازمی ہے، جاری رکھنے کے لیے ایپ اپڈیٹ کریں","ڈیٹا برآمد کریں","ڈیٹا درآمد کریں","اپنا پیغام، ترتیبات اور ڈیٹا ایک فائل میں محفوظ کریں یا اس سے بحال کریں","ڈیٹا برآمد ہو گیا","ڈیٹا برآمد نہیں ہو سکا","درآمد موجودہ پیغام، ترتیبات اور ڈیٹا بدل دے گا۔ جاری رکھیں؟","ڈیٹا درآمد ہو گیا","ڈیٹا درآمد نہیں ہو سکا، فائل جانچیں"],
"id":["Periksa pembaruan","Memeriksa pembaruan…","Aplikasi sudah terbaru, tidak ada versi lebih baru","Tidak dapat memeriksa pembaruan, periksa koneksi Anda","Pembaruan baru tersedia","Versi baru","Unduh pembaruan","Nanti","Pembaruan ini wajib, perbarui aplikasi untuk melanjutkan","Ekspor data","Impor data","Simpan pesan, pengaturan, dan data Anda ke satu berkas, atau pulihkan darinya","Data diekspor","Tidak dapat mengekspor data","Impor akan mengganti pesan, pengaturan, dan data Anda saat ini. Lanjutkan?","Data diimpor","Tidak dapat mengimpor data, periksa berkasnya"],
"ms":["Semak kemas kini","Menyemak kemas kini…","Apl sudah terkini, tiada versi lebih baharu","Tidak dapat menyemak kemas kini, semak sambungan anda","Kemas kini baharu tersedia","Versi baharu","Muat turun kemas kini","Kemudian","Kemas kini ini wajib, kemas kini apl untuk meneruskan","Eksport data","Import data","Simpan mesej, tetapan dan data anda ke satu fail, atau pulihkannya daripadanya","Data dieksport","Tidak dapat mengeksport data","Import akan menggantikan mesej, tetapan dan data semasa anda. Teruskan?","Data diimport","Tidak dapat mengimport data, semak failnya"],
"hi":["अपडेट जाँचें","अपडेट जाँचे जा रहे हैं…","ऐप अप टू डेट है, कोई नया संस्करण नहीं","अपडेट नहीं जाँचे जा सके, कनेक्शन देखें","नया अपडेट उपलब्ध है","नया संस्करण","अपडेट डाउनलोड करें","बाद में","यह अपडेट अनिवार्य है, जारी रखने के लिए ऐप अपडेट करें","डेटा निर्यात करें","डेटा आयात करें","अपना संदेश, सेटिंग्स और डेटा एक फ़ाइल में सहेजें, या उससे पुनर्स्थापित करें","डेटा निर्यात हुआ","डेटा निर्यात नहीं हो सका","आयात आपका वर्तमान संदेश, सेटिंग्स और डेटा बदल देगा। जारी रखें?","डेटा आयात हुआ","डेटा आयात नहीं हो सका, फ़ाइल जाँचें"],
"bn":["আপডেট পরীক্ষা করুন","আপডেট পরীক্ষা হচ্ছে…","অ্যাপটি আপ টু ডেট, নতুন সংস্করণ নেই","আপডেট পরীক্ষা করা যায়নি, সংযোগ দেখুন","নতুন আপডেট পাওয়া যাচ্ছে","নতুন সংস্করণ","আপডেট ডাউনলোড করুন","পরে","এই আপডেটটি বাধ্যতামূলক, চালিয়ে যেতে অ্যাপ আপডেট করুন","ডেটা রপ্তানি করুন","ডেটা আমদানি করুন","আপনার বার্তা, সেটিংস ও ডেটা একটি ফাইলে সংরক্ষণ করুন, বা তা থেকে ফিরিয়ে আনুন","ডেটা রপ্তানি হয়েছে","ডেটা রপ্তানি করা যায়নি","আমদানি আপনার বর্তমান বার্তা, সেটিংস ও ডেটা বদলে দেবে। চালিয়ে যাবেন?","ডেটা আমদানি হয়েছে","ডেটা আমদানি করা যায়নি, ফাইলটি যাচাই করুন"],
"zh-CN":["检查更新","正在检查更新…","应用已是最新，没有更新版本","无法检查更新，请检查连接","有新更新可用","新版本","下载更新","稍后","此更新为强制更新，请更新应用后继续","导出数据","导入数据","将您的消息、设置和数据保存到一个文件，或从中恢复","数据已导出","无法导出数据","导入将替换您当前的消息、设置和数据。继续吗？","数据已导入","无法导入数据，请确认文件有效"],
"ja":["アップデートを確認","アップデートを確認中…","アプリは最新です。新しいバージョンはありません","アップデートを確認できません。接続を確認してください","新しいアップデートがあります","新しいバージョン","アップデートをダウンロード","後で","このアップデートは必須です。続けるにはアプリを更新してください","データをエクスポート","データをインポート","メッセージ、設定、データを1つのファイルに保存、またはそこから復元","データをエクスポートしました","データをエクスポートできませんでした","インポートすると現在のメッセージ、設定、データが置き換わります。続けますか？","データをインポートしました","データをインポートできませんでした。ファイルを確認してください"],
"ko":["업데이트 확인","업데이트 확인 중…","앱이 최신 상태입니다. 새 버전이 없습니다","업데이트를 확인할 수 없습니다. 연결을 확인하세요","새 업데이트가 있습니다","새 버전","업데이트 다운로드","나중에","이 업데이트는 필수입니다. 계속하려면 앱을 업데이트하세요","데이터 내보내기","데이터 가져오기","메시지, 설정, 데이터를 파일 하나로 저장하거나 거기서 복원하세요","데이터를 내보냈습니다","데이터를 내보낼 수 없습니다","가져오면 현재 메시지, 설정, 데이터가 교체됩니다. 계속할까요?","데이터를 가져왔습니다","데이터를 가져올 수 없습니다. 파일을 확인하세요"],
"pl":["Sprawdź aktualizacje","Sprawdzanie aktualizacji…","Aplikacja jest aktualna, brak nowszej wersji","Nie udało się sprawdzić aktualizacji, sprawdź połączenie","Dostępna jest nowa aktualizacja","Nowa wersja","Pobierz aktualizację","Później","Ta aktualizacja jest obowiązkowa, zaktualizuj aplikację, aby kontynuować","Eksportuj dane","Importuj dane","Zapisz wiadomość, ustawienia i dane do jednego pliku lub przywróć je z niego","Dane wyeksportowano","Nie udało się wyeksportować danych","Import zastąpi bieżącą wiadomość, ustawienia i dane. Kontynuować?","Dane zaimportowano","Nie udało się zaimportować danych, sprawdź plik"],
"nl":["Controleren op updates","Controleren op updates…","De app is up-to-date, geen nieuwere versie","Kan niet controleren op updates, controleer je verbinding","Er is een nieuwe update beschikbaar","Nieuwe versie","Update downloaden","Later","Deze update is verplicht, werk de app bij om door te gaan","Gegevens exporteren","Gegevens importeren","Bewaar je bericht, instellingen en gegevens in één bestand, of herstel ze daaruit","Gegevens geëxporteerd","Kan gegevens niet exporteren","Importeren vervangt je huidige bericht, instellingen en gegevens. Doorgaan?","Gegevens geïmporteerd","Kan gegevens niet importeren, controleer het bestand"],
"sv":["Sök efter uppdateringar","Söker efter uppdateringar…","Appen är uppdaterad, ingen nyare version","Kunde inte söka efter uppdateringar, kontrollera anslutningen","En ny uppdatering finns","Ny version","Ladda ner uppdatering","Senare","Denna uppdatering är obligatorisk, uppdatera appen för att fortsätta","Exportera data","Importera data","Spara ditt meddelande, inställningar och data till en fil, eller återställ dem från den","Data exporterad","Kunde inte exportera data","Import ersätter ditt nuvarande meddelande, inställningar och data. Fortsätt?","Data importerad","Kunde inte importera data, kontrollera filen"],
"no":["Se etter oppdateringer","Ser etter oppdateringer…","Appen er oppdatert, ingen nyere versjon","Kunne ikke se etter oppdateringer, sjekk tilkoblingen","En ny oppdatering er tilgjengelig","Ny versjon","Last ned oppdatering","Senere","Denne oppdateringen er obligatorisk, oppdater appen for å fortsette","Eksporter data","Importer data","Lagre meldingen, innstillingene og dataene dine til én fil, eller gjenopprett dem fra den","Data eksportert","Kunne ikke eksportere data","Import erstatter nåværende melding, innstillinger og data. Fortsette?","Data importert","Kunne ikke importere data, sjekk filen"],
"da":["Søg efter opdateringer","Søger efter opdateringer…","Appen er opdateret, ingen nyere version","Kunne ikke søge efter opdateringer, tjek forbindelsen","En ny opdatering er tilgængelig","Ny version","Download opdatering","Senere","Denne opdatering er obligatorisk, opdater appen for at fortsætte","Eksportér data","Importér data","Gem din besked, indstillinger og data i én fil, eller gendan dem fra den","Data eksporteret","Kunne ikke eksportere data","Import erstatter din nuværende besked, indstillinger og data. Fortsæt?","Data importeret","Kunne ikke importere data, tjek filen"],
"fi":["Tarkista päivitykset","Tarkistetaan päivityksiä…","Sovellus on ajan tasalla, ei uudempaa versiota","Päivityksiä ei voitu tarkistaa, tarkista yhteys","Uusi päivitys on saatavilla","Uusi versio","Lataa päivitys","Myöhemmin","Tämä päivitys on pakollinen, päivitä sovellus jatkaaksesi","Vie tiedot","Tuo tiedot","Tallenna viestisi, asetuksesi ja tietosi yhteen tiedostoon tai palauta ne siitä","Tiedot viety","Tietoja ei voitu viedä","Tuonti korvaa nykyisen viestisi, asetuksesi ja tietosi. Jatketaanko?","Tiedot tuotu","Tietoja ei voitu tuoda, tarkista tiedosto"],
"el":["Έλεγχος για ενημερώσεις","Έλεγχος για ενημερώσεις…","Η εφαρμογή είναι ενημερωμένη, δεν υπάρχει νεότερη έκδοση","Δεν ήταν δυνατός ο έλεγχος ενημερώσεων, ελέγξτε τη σύνδεση","Υπάρχει νέα ενημέρωση","Νέα έκδοση","Λήψη ενημέρωσης","Αργότερα","Αυτή η ενημέρωση είναι υποχρεωτική, ενημερώστε την εφαρμογή για να συνεχίσετε","Εξαγωγή δεδομένων","Εισαγωγή δεδομένων","Αποθηκεύστε το μήνυμα, τις ρυθμίσεις και τα δεδομένα σας σε ένα αρχείο ή επαναφέρετέ τα από αυτό","Τα δεδομένα εξήχθησαν","Δεν ήταν δυνατή η εξαγωγή δεδομένων","Η εισαγωγή θα αντικαταστήσει το τρέχον μήνυμα, ρυθμίσεις και δεδομένα. Συνέχεια;","Τα δεδομένα εισήχθησαν","Δεν ήταν δυνατή η εισαγωγή δεδομένων, ελέγξτε το αρχείο"],
"he":["בדוק עדכונים","בודק עדכונים…","האפליקציה מעודכנת, אין גרסה חדשה יותר","לא ניתן לבדוק עדכונים, בדוק את החיבור","עדכון חדש זמין","גרסה חדשה","הורדת עדכון","מאוחר יותר","עדכון זה חובה, עדכן את האפליקציה כדי להמשיך","ייצוא נתונים","ייבוא נתונים","שמור את ההודעה, ההגדרות והנתונים שלך לקובץ אחד, או שחזר אותם ממנו","הנתונים יוצאו","לא ניתן לייצא נתונים","הייבוא יחליף את ההודעה, ההגדרות והנתונים הנוכחיים שלך. להמשיך?","הנתונים יובאו","לא ניתן לייבא נתונים, בדוק את הקובץ"],
"th":["ตรวจสอบการอัปเดต","กำลังตรวจสอบการอัปเดต…","แอปเป็นเวอร์ชันล่าสุดแล้ว ไม่มีเวอร์ชันใหม่กว่า","ตรวจสอบการอัปเดตไม่ได้ โปรดตรวจการเชื่อมต่อ","มีการอัปเดตใหม่","เวอร์ชันใหม่","ดาวน์โหลดการอัปเดต","ภายหลัง","การอัปเดตนี้บังคับ โปรดอัปเดตแอปเพื่อดำเนินการต่อ","ส่งออกข้อมูล","นำเข้าข้อมูล","บันทึกข้อความ การตั้งค่า และข้อมูลของคุณลงไฟล์เดียว หรือคืนค่าจากไฟล์นั้น","ส่งออกข้อมูลแล้ว","ส่งออกข้อมูลไม่ได้","การนำเข้าจะแทนที่ข้อความ การตั้งค่า และข้อมูลปัจจุบันของคุณ ดำเนินการต่อ?","นำเข้าข้อมูลแล้ว","นำเข้าข้อมูลไม่ได้ โปรดตรวจไฟล์"],
"vi":["Kiểm tra bản cập nhật","Đang kiểm tra bản cập nhật…","Ứng dụng đã mới nhất, không có phiên bản mới hơn","Không kiểm tra được bản cập nhật, hãy kiểm tra kết nối","Có bản cập nhật mới","Phiên bản mới","Tải bản cập nhật","Để sau","Bản cập nhật này bắt buộc, hãy cập nhật ứng dụng để tiếp tục","Xuất dữ liệu","Nhập dữ liệu","Lưu tin nhắn, cài đặt và dữ liệu của bạn vào một tệp, hoặc khôi phục từ đó","Đã xuất dữ liệu","Không xuất được dữ liệu","Nhập sẽ thay thế tin nhắn, cài đặt và dữ liệu hiện tại của bạn. Tiếp tục?","Đã nhập dữ liệu","Không nhập được dữ liệu, hãy kiểm tra tệp"],
"cs":["Zkontrolovat aktualizace","Kontrola aktualizací…","Aplikace je aktuální, žádná novější verze","Aktualizace se nepodařilo zkontrolovat, zkontrolujte připojení","Je k dispozici nová aktualizace","Nová verze","Stáhnout aktualizaci","Později","Tato aktualizace je povinná, aktualizujte aplikaci pro pokračování","Exportovat data","Importovat data","Uložte zprávu, nastavení a data do jednoho souboru, nebo je z něj obnovte","Data exportována","Data se nepodařilo exportovat","Import nahradí vaši současnou zprávu, nastavení a data. Pokračovat?","Data importována","Data se nepodařilo importovat, zkontrolujte soubor"],
"ro":["Verificați actualizările","Se verifică actualizările…","Aplicația este actualizată, nicio versiune mai nouă","Nu s-au putut verifica actualizările, verificați conexiunea","Este disponibilă o actualizare nouă","Versiune nouă","Descărcați actualizarea","Mai târziu","Această actualizare este obligatorie, actualizați aplicația pentru a continua","Exportă datele","Importă datele","Salvați mesajul, setările și datele într-un singur fișier sau restaurați-le din el","Date exportate","Nu s-au putut exporta datele","Importul va înlocui mesajul, setările și datele curente. Continuați?","Date importate","Nu s-au putut importa datele, verificați fișierul"],
"hu":["Frissítések keresése","Frissítések keresése…","Az alkalmazás naprakész, nincs újabb verzió","Nem sikerült frissítéseket keresni, ellenőrizze a kapcsolatot","Új frissítés érhető el","Új verzió","Frissítés letöltése","Később","Ez a frissítés kötelező, a folytatáshoz frissítse az alkalmazást","Adatok exportálása","Adatok importálása","Mentse üzenetét, beállításait és adatait egy fájlba, vagy állítsa vissza onnan","Adatok exportálva","Nem sikerült exportálni az adatokat","Az importálás lecseréli jelenlegi üzenetét, beállításait és adatait. Folytatja?","Adatok importálva","Nem sikerült importálni az adatokat, ellenőrizze a fájlt"],
}


LANGS = ["ar","en","ru","uk","de","fr","es","it","pt","tr","fa","ur","id","ms","hi","bn",
"zh-CN","ja","ko","pl","nl","sv","no","da","fi","el","he","th","vi","cs","ro","hu"]
NAMES = {"ar":"العربية","en":"English","ru":"Русский","uk":"Українська","de":"Deutsch",
"fr":"Français","es":"Español","it":"Italiano","pt":"Português","tr":"Türkçe","fa":"فارسی",
"ur":"اردو","id":"Bahasa Indonesia","ms":"Bahasa Melayu","hi":"हिन्दी","bn":"বাংলা",
"zh-CN":"中文","ja":"日本語","ko":"한국어","pl":"Polski","nl":"Nederlands","sv":"Svenska",
"no":"Norsk","da":"Dansk","fi":"Suomi","el":"Ελληνικά","he":"עברית","th":"ไทย","vi":"Tiếng Việt",
"cs":"Čeština","ro":"Română","hu":"Magyar"}
RTL = {"ar","fa","ur","he"}

def esc(s):
    return s.replace("\\","\\\\").replace('"','\\"').replace("\n","\\n")

out = []
out.append("package com.alaataheri.invoicephone;\n")
out.append("/** نصوص الواجهة بـ32 لغة — مولّد من tools/gen_strings.py، لا تحرّره يدويًا */")
out.append("public final class Strings {")
out.append("    public static final String[] LANGS = {" + ",".join(f'"{l}"' for l in LANGS) + "};")
out.append("    public static final String[] NAMES = {" + ",".join(f'"{esc(NAMES[l])}"' for l in LANGS) + "};")
for i,k in enumerate(KEYS):
    out.append(f"    public static final int {k.upper()} = {i};")
out.append("    private static final String[][] T = {")
for lang in LANGS:
    row = T[lang] + [WA[lang], WA[lang].split("\n")[3]] + EXTRA[lang] + EXTRA2[lang] + EXTRA3[lang] + EXTRA4[lang] + EXTRA5[lang] + EXTRA6[lang] + EXTRA7[lang] + EXTRA8[lang] + EXTRA9[lang]
    assert len(row) == len(KEYS), (lang, len(row))
    out.append("        {" + ",".join(f'"{esc(s)}"' for s in row) + "}, // " + lang)
out.append("    };")
out.append("""
    private Strings() {}
    public static int indexOf(String lang) {
        for (int i = 0; i < LANGS.length; i++) if (LANGS[i].equals(lang)) return i;
        return 0;
    }
    public static String get(String lang, int key) { return T[indexOf(lang)][key]; }
    public static boolean isRtl(String lang) {
        return lang.equals("ar") || lang.equals("fa") || lang.equals("ur") || lang.equals("he");
    }
}""")

dest = os.path.join(os.path.dirname(__file__),
    "../app/src/main/java/com/alaataheri/invoicephone/Strings.java")
with open(dest, "w", encoding="utf-8") as f:
    f.write("\n".join(out) + "\n")
print("Strings.java written:", len(LANGS), "languages x", len(KEYS), "keys")
