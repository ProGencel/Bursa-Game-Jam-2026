# Overthink jam ilerlemesi

- Host (Sense) fizik, spawn, AI, çözümleme, mermi isabeti, skor ve Game Over durumunu yönetiyor. Maç, Client (Logic) bağlandığında başlıyor.
- Client 30 Hz dünya snapshot'larından oyuncuları, Bubble ve mermileri gövdesiz kopyalar olarak çiziyor. Konumlar FPS'ten bağımsız yumuşatılıyor. TCP tamponları sınırlı ve E basışları kümülatif sayaçla iletiliyor.
- Logic E ile yakındaki Bubble'ı çözümlüyor ve Bubble yeşil görünüyor. Sense hareket ederken E ile ateş ediyor. Yalnızca çözümlenmiş Bubble ölüyor ve skor bir kez artıyor.
- Ana menü, IPv4 ile Host/Join, bağlantı durumu, skor ve süre HUD'u, Game Over ve yeniden maç akışı tamamlandı. Mevcut prototip atlası kullanılıyor.
- Java 17 ile `:lwjgl3:classes` başarılı. Yerel TCP testi hareket, spawn, mermi ömrü, çözümleme, skor, Game Over, yeniden maç ve kopma akışlarından geçti.
- Kalan doğrulama iki fiziksel bilgisayarda aynı Wi-Fi üzerinden bağlantı ve hareket akıcılığı.
