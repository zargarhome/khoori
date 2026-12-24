<?php
/**
 * نمونه فایل تنظیمات سرور همگام‌سازی خوری‌آموز (این فایل را با نام config.php کپی کنید)
 * پیشنهاد امنیتی: در صورت امکان پوشه data_dir را خارج از public_html قرار دهید.
 */
return [
    // حالت ذخیره‌سازی پیش‌فرض:
    //   'auto'  -> اگر MySQL در دسترس باشد از MySQL استفاده می‌کند، در غیر این صورت فایل JSON بدون دیتابیس
    //   'mysql' -> فقط پایگاه داده MySQL
    //   'file'  -> فقط فایل JSON بدون نیاز به دیتابیس
    'storage_mode' => 'auto',

    // اگر true باشد، کاربر می‌تواند از داخل اپلیکیشن بین MySQL و File جابه‌جا شود
    // برای امنیت بیشتر در هاست‌های عمومی، false بگذارید و تغییر حالت را فقط با admin_key انجام دهید.
    'allow_client_mode_switch' => false,

    // اگر true باشد، تغییر حالت از طریق API مدیریت مسدود می‌شود و فقط config.php معتبر است.
    'lock_storage_mode' => false,

    // مسیر ذخیره‌سازی فایل JSON (پیشنهاد: '/home/USERNAME/khuri_storage' خارج از public_html)
    'data_dir' => __DIR__ . '/storage',

    // کلید مدیریت برای مشاهده آمار، تغییر حالت سرور و انتقال داده بین File ↔ MySQL
    // پیشنهاد: به‌جای متن ساده، هش ساخته شده با password_hash('کلید_قوی', PASSWORD_DEFAULT) را در admin_key_hash بگذارید.
    'admin_key' => '',
    'admin_key_hash' => '',

    // اطلاعات پایگاه داده MySQL (اگر فقط حالت 'file' استفاده می‌کنید، این بخش را خالی بگذارید)
    'db_host' => 'localhost',
    'db_name' => '',
    'db_user' => '',
    'db_pass' => '',
];
