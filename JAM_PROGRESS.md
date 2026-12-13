# Overthink jam ilerlemesi

- Sense (host) WASD ile hareket eder ve fareyle nişan alıp tıklayarak elinden mermi atar. Mermi düşünceyi işaretler. Logic (client) WASD ile yaklaşır ve E ile işaretli düşünceyi yok eder.
- Test Mode aynı simülasyonu bağlantısız çalıştırır. K, önceki karakterin girdilerini sıfırlayarak rol değiştirir.
- Melatonin ve Dream Dust ortaktır. Merkeze ulaşan düşünceler Melatonini azaltır. Pozitif ilerleme sıfıra düşerse oyun kaybedilir, %100'e ulaşırsa kazanılır.
- %20, %40, %60 ve %80 eşiklerinde simülasyon durur. İki oyuncu da seçim yapabilir. 15 saniye sonunda uygun bir seçenek otomatik uygulanır.
- Mevcut atlasın çocuk, mermi ve karakter görselleri, renk değiştiren düşünceler, kısa efektler, Türkçe menü/HUD ve mevcut ses dosyaları kullanılıyor. Müzik ve efekt seviyeleri ayrı kaydediliyor.
- Java 17 ile `:lwjgl3:classes`, masaüstü Test Mode ve TCP loopback doğrulandı. Loopback'te mermi ve işaretleme, tek E basışıyla iki tarafta silinme, ortak kaynaklar, client güçlendirme seçimi ve kaybetme sonucu kontrol edildi.
- Kamera %20 yakınlaştırıldı. Çocuk karakterlerin altında çiziliyor ve oyuncular için görseline uygun bir çarpışma sınırı var.
- Altı karakterli oda kodu UDP yayınla bulunuyor. Geçerli kodla UDP keşfi ve TCP eşitlemesi aynı bilgisayarda doğrulandı.
- İki fiziksel bilgisayarla Wi-Fi testi yapılmadı. Tiled, class özelliklerinin varsayılanları için proje yolu uyarısı veriyor. Harita masaüstü testinde açıldı.
