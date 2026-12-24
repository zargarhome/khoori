package com.example.data.seed

import com.example.data.model.StoryEntity

/**
 * Authentic Khuri folktales and songs transcribed directly from
 * Bahram Faravashi's "Vāže Nāme-ye Xūri" (pp. 97–110).
 */
object SeedStories {

    fun allStories(): List<StoryEntity> = listOf(
        StoryEntity(
            id = "shah_abbas",
            titleFa = "داستان شاه عباس (پادشاه و بازوبند)",
            subtitleFa = "قصه کهن خوری درباره جوانمردی، سرنوشت و نشانه بازوبند",
            narratorNote = "نقل شده توسط آقای اسمعیل غلامرضائی — واژه‌نامه خوری بهرام فره‌وشی",
            type = "story",
            khuriLatinText = """pādešāi bie beše be eškār. nemā šum ki bebi mena biu~ biayen be ābade feyun. bešande tu ye ābade dēe ma°nzelu~ kard o dare saraye ye piro marde o ye piro ženi. bediu~ ke ye doduye por ǰuhuni tu in serā.

pādešā a vazirye begot ke in dodu bare mo~ derese heka°. vazir beše kenāgare in pira mart pirāmarde begōt ke pādešā dode tehe dego, gote ča gahtar az i ke dode mu~ pādešā hekāye. dodugu~ ay kar barā pādeša, sibi ke pādešā digavie bušu, bāzubandunie az bāzugie hekard. o a doduge dā. bugute age hāmelā bebehi o xodā pose hedayi sare hāf sālagehē ravunagu~ kard be mollā.

āvax posu sare haf sālagehē ravunagu~ kard be mollā pēišim ke az mollā biāvo miune kičā šā gāzigu~ bedar āvā. āvax hama~ posu a tax nešt va šā bi vazire dasse rās o dasse čap va mire ɣazo. ye posugi fozulei kar, a mire ɣazove begot ke guže em begi beber, mire ɣezo guže pusuge bebeyri.

māye posu biāu bedare serāye a~ gaočo banāye kar dešmin hedei. āvax posu ā māye begot ke pie mo~ de ku? pie feye begot i~ pie tehe~. begot ke pie mo~ nessen. posu beše ye kēerdi argrafte o biao kenagare māye, begote agā piā nešune manei neidei dekožamat. maye bše bāzubende biāvard o de bāzuye posuge bas.

posu bešei az i~ šar be a~ šar, tā posu bogoy be mahalle ke pie bi, dame dokkune baqāle beše šāgard bi. kanize dode vazir biavo dame dokku~, āšoq i~ posu bebi. ye šovom šā lebase dārvišehe degār kar tā begoy be dame dokkune a~ posu, bogute: hu baq madadi, mahmun dus diri? bugute bale befarmā.

sebi asār gardehan be dokkune posu o bešaha~ be mānzelu~. āvax pādešā ɣazabe kart, bešahande posugun bini. mire ɣazo lebāse garie bedār kar, bedie ke bāzu bende pādešāhām de bāzuge basso. arxeiz nešt biše kenāgare pādešā begote bāzubendunata~ ke go~ hebịa bi de kenāgare i~ posu bi. pādešā ālosi va rive posuge be busie a vazirie begot ke dode tā o poso mo~ biahande va hami aɣ dekarem bare posaom.""",
            persianText = """پادشاهی بود که رفت به شکار. نماز شام که شد نتوانستند برگردند به آبادی خودشان. رفتند به آبادی دیگری و در سرای یک پیرمرد و یک پیرزن منزل کردند. دیدند که یک دختر بسیار زیبا در این سرا هست.

پادشاه به وزیر گفت که این دختر را برای من خواستگاری کن. وزیر رفت پیش پیرمرد و گفت که پادشاه دختر تو را می‌خواهد. گفت چه بهتر از این که دختر من را بخواهد. دختر را عقد کردند برای پادشاه. صبح که پادشاه می‌خواست برود، بازوبند خود را از بازویش باز کرد و به دختر داد و گفت: اگر باردار شدی و خدا پسری به تو داد، سر هفت‌سالگی این بازوبند را به بازویش ببند و روانه کن مرا پیدا کند.

آن وقت پسر سر هفت‌سالگی روانه شد به مکتب (ملا). ظهر که از مدرسه آمد، میان کوچه بازی شاه‌وزیر درآوردند. پسر به تخت نشست و شاه شد، وزیر دست راست و دست چپ و میرغضب. یک پسر فضولی کرد؛ گفت گوش این را بگیر و ببر، میرغضب گوش پسر را برید!

مادر پسر به در سرای آن بچه آمد و بنا کرد دشنام دادن که تو بی‌در برای چه گوش بچه‌ام را بریدی؟ آن وقت پسر به مادرش گفت پدر من کجاست؟ مادر گفت این پدر توست. گفت نه، پدر من نیست! پسر کاردی گرفت و گفت اگر پدرم را نشان ندهی نمی‌گذارم. مادر رفت بازوبند را آورد و به بازوی پسر بست.

پسر از این شهر به آن شهر رفت تا رسید به محلی که پدرش بود، در دکان بقالی شاگرد شد. کنیز دختر وزیر کنار دکان آمد و چشمش به این پسر افتاد؛ دختر وزیر عاشق او شد. یک شب شاه لباس درویشی پوشید و آمد دم دکان پسر و گفت: «هو حق مددی، مهمان دوست داری؟» پسر گفت: «بله بفرما!»

صبح که شاه بازگشت، غضب کرد و گفت پسر را بیاورند. میرغضب لباسش را که درآورد دید بازوبند گمشده پادشاه به بازویش بسته است! پادشاه برخاست و روی پسر را بوسید و به وزیر گفت: دختر تو از آنِ پسر من! همان ساعت عقد کردند برای پسر.""",
            linkedKeywords = "pī,pos,dodu,serā,guž,goy,dus,sebi,nemā šum,ǰohu~,bāzuband",
            imageKey = "shah_abbas",
            pdfPages = "ص ۹۷ تا ۱۰۳",
        ),
        StoryEntity(
            id = "rostam_sohrab",
            titleFa = "داستان رستم و سهراب",
            subtitleFa = "روایت حماسی شاهنامه به گویش کهن خوری",
            narratorNote = "برگرفته از شاهنامه‌خوانی یوسف پسر حسین نور — واژه‌نامه خوری بهرام فره‌وشی",
            type = "story",
            khuriLatinText = """ženu biu heniv tā yē owsāngi barat būšān. dušo ke bešehām serāye honār, yusofe pos-e hoseyne nūr, keteybe šāhnūmage ardefānd o āvax ke ardefānde ye owsāngi bie~ az rostom o sohrāb.

rostām ke dezūni yeki az delīrūni irun biagān, degavie bešu be eškār ke ye gūri, čegumi eškār kā. āvax ke beše be ǰangāl tiriye bekoss o ye gurie biyākond o kabove kard o befārdi o befā°ft. aspe vel kart ke āǰi bečarri. āvax ke ēv do ho bi, čān nafār az mardomun tork ke došmani irun behande biāvehand o āǰi aspe rostāmo begeraft o beneviun.

rostām ke az ho alossi bedie aspe ni, xeyle ɣossāgi bebi. zine aspie argraft o de pešte graft o rade sāmmuni aspie begeraft o beše. beše tā be ye ǰāyi gōi ke dogotun samangun, beše dare serāye pādešaye samangun va bogote ke mon asbema~ gone karda°, radiyām biyāvarda° tā ilu o tā dego asbe mo adiye kari, yā asbemo adie ka° yā hameye mardeme ilu dekožamun.

pādšā samangun bogote ke hami biu beniv, māndage biako~ asbā adite. rosta°m āǰi ye šo bemānd. šo ke tu kaya° befāfta bi ye vax bedia ke dari kaya° atā še, o ye dōdugi čeroi de dasse bio a tu āvo. gote: mo dode pādešā samangunām o az ta owsāngune poriyān biyašnoyo o āšeye tā bebiāhān.

āvax rostom ravunage kart pie dodu bie, o ān dodugun a rostām dā. rostām čōn šo de āǰi bi, āvax ke digaviye bešu, ye bāzubendiye a ženei dā. o gote in guž dir: āvax ke gāčagat be donyā āvo, aga dood bien i~ bar ǰihize buyen, aga pōs bien, i~ bar nešunage buyen ke bebuye mo adiām kā. tā gāčā be donyā āvo, ye posu bien ke māye nume i~ posuge sohrāb henā.""",
            persianText = """زن، بیا بنشین تا یک افسانه‌ای برایت بگویم. دیشب که رفتم به سرای هنر، یوسف پسر حسین نور کتاب شاهنامه می‌خواند و آن‌وقت که می‌خواند، افسانه‌ای بود از رستم و سهراب.

رستم که می‌دانی یکی از دلیران ایران بوده است، می‌خواست برود به شکار که گوری چیزی شکار کند. رفت به جنگل، تیری زد و گوری بیفکند و کباب کرد و خورد و خفت. اسب خود را رها کرد که آنجا بچرد. آن‌وقت که در خواب بود، چند نفر از مردمان ترک که دشمن ایران بودند آمدند و اسب رستم را گرفتند و بردند.

رستم که از خواب برخاست دید اسبش نیست، بسیار غصه‌دار شد. زین اسبش را برگرفت و به پشت گرفت و رد سم‌های اسبش را گرفت و رفت. رفت تا به یک جایی رسید که می‌گفتند سمنگان. رفت به در سرای پادشاه سمنگان و گفت من اسب خودم را گم کرده‌ام، ردش را آورده‌ام تا اینجا و تو باید اسب مرا پیدا کنی یا همه مردم اینجا را می‌کشم!

پادشاه سمنگان گفت حالا بیا بنشین، خستگی را بیفکن، اسبت پیدا می‌شود. رستم آنجا یک شب بماند. شب که توی خانه خفته بود، یک وقت دید در خانه باز شد و یک دختر چراغی به دستش درون آمد. گفت من دختر پادشاه سمنگان هستم و از تو افسانه‌های زیاد شنیده‌ام و عاشق تو شده‌ام.

آن‌وقت رستم روانه کرد پدر دختر بیاید و دختر را به رستم داد. رستم چند شب آنجا بود. موقع رفتن بازوبندی به زنش داد و گفت این را گوش دار (نگهدار): اگر بچه‌ات دختر بود این برای جهیزش باشد، و اگر پسر بود این برای نشانه باشد که بتواند مرا پیدا کند. تا بچه به دنیا آمد، پسری بود که مادرش نامش را سهراب نهاد.""",
            linkedKeywords = "heni,owsā°ng,asb,došmo~,mānda°,bāzuband,pos,dodu,mā,pī",
            imageKey = "rostam_sohrab",
            pdfPages = "ص ۱۰۴ تا ۱۰۷",
        ),
        StoryEntity(
            id = "song_tandorost",
            titleFa = "ترانه: تن درست و دل شاد",
            subtitleFa = "سروده مردمی درباره قناعت و زندگی ساده در خور",
            narratorNote = "ترانه‌های محلی خور — واژه‌نامه خوری بهرام فره‌وشی",
            type = "song",
            khuriLatinText = """tane deress o dele šād o nūne ga°nna°m o gešt
miyuna° bāb rafīɣī na por ǰohun o na žešt
seraye moxtasari bā dar o koline deres
darune kolle ze ču, buyen o dovāle xešt
mano rafīɣ de ā~ tu be sār barem šov o ri
be dār mayu ke begīni kā a ǰuhune mešt""",
            persianText = """تن درست و دل شاد و نان گندم و گوشت
میان‌باب رفیقی نه زیاد خوشگل و نه زشت
سرای کوچکی با در و کلون درست
درها همه از چوب باشند و دیوارش از خشت
من و رفیق در آن تو به سر بریم شب و روز
بیرون میا که ببینی چه کسی به جهان کثافت کرد""",
            linkedKeywords = "del,ga°nām,serā,koli~,ǰohu~,ri",
            imageKey = "songs",
            pdfPages = "ص ۱۰۸",
        ),
        StoryEntity(
            id = "song_mahtov",
            titleFa = "ترانه: شو مهتاب و روشنا کیچگونن",
            subtitleFa = "تصویر شب‌های مهتابی و شب‌نشینی در کوچه‌های خور",
            narratorNote = "ترانه‌های محلی خور — واژه‌نامه خوری بهرام فره‌وشی",
            type = "song",
            khuriLatinText = """šove mähtov o rušnā kīčagunen
tu kīčā čei risunen āyarūnen
tu kīcā az miyūne dodugun ēyv
mahē čārdā miyune sāragune""",
            persianText = """شب مهتاب و کوچه‌ها روشن است
در کوچه چرخ ریسان و شب‌نشینی است
توی کوچه از میان دختران، یکی
ماه چهارده میان ستارگان است""",
            linkedKeywords = "āyarun,dodu,māh,sāra°",
            imageKey = "songs",
            pdfPages = "ص ۱۰۹",
        ),
        StoryEntity(
            id = "song_owsang",
            titleFa = "ترانه: ای که اوسنگن پری",
            subtitleFa = "دو بیتی عاشقانه خوری",
            narratorNote = "ترانه‌های محلی خور — واژه‌نامه خوری بهرام فره‌وشی",
            type = "song",
            khuriLatinText = """ey ke owsāngen parī, pī, rīve tā°
denganām herǰā asīrune tā° han
kār zanǰīle hekardā mive tā""",
            persianText = """ای که افسانه است پری پیش روی تو
هرجا نگاه می‌کنم اسیران تو هستند
کار زنجیر را کرده است موی تو""",
            linkedKeywords = "owsā°ng,pī",
            imageKey = "songs",
            pdfPages = "ص ۱۰۹",
        ),
        StoryEntity(
            id = "song_emamun",
            titleFa = "ترانه: دین پدر و مادر",
            subtitleFa = "دوبیتی کهن خوری درباره پایبندی به میراث نیاکان",
            narratorNote = "ترانه‌های محلی خور — واژه‌نامه خوری بهرام فره‌وشی",
            type = "song",
            khuriLatinText = """emamun nēgo ke ā māmbār gazi
pā a rōčūnā nahi addār gazi
emamun nēgo ke bū pišvāyamun
xōbamune dine pi o māyamun""",
            persianText = """ما او را نمی‌خواهیم که به منبر بجهد
پا را روی پله بگذارد به بالا بجهد
ما نمی‌خواهیم که او پیشوای ما باشد
خوبمان است دین پدر و مادرمان""",
            linkedKeywords = "pī,mā",
            imageKey = "songs",
            pdfPages = "ص ۱۰۸",
        ),
        StoryEntity(
            id = "song_peste",
            titleFa = "ترانه: رفتم به باغ پسته",
            subtitleFa = "ترانه شاد و آهنگین محلی خور",
            narratorNote = "ترانه‌های محلی خور — واژه‌نامه خوری بهرام فره‌وشی",
            type = "song",
            khuriLatinText = """raftām be bāɣe pesse
dida~ ɣezāl nešesse
sangi zadom be gušeš
gušvārehāš šikesse
in bare bāz ār dovidām
un bare bāz ār dovidām
ye ǰof ǰurāb xaridām
pāy arus kašidām""",
            persianText = """رفتم به باغ پسته
دیدم غزال نشسته
سنگی زدم به گوشش
گوشواره‌هایش شکسته
این در را باز کن دویدم
آن در را باز کن دویدم
یک جفت جوراب خریدم
پای عروس کشیدم""",
            linkedKeywords = "pessa°,guž",
            imageKey = "songs",
            pdfPages = "ص ۱۱۰",
        ),
    )
}
