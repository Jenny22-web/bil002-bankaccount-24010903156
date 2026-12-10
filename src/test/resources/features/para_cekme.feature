Feature: Para Çekme
  Müşteri hesabından para çekmek istiyor. Bakiye ve günlük çekim limiti kurallarına uyulmalı.

  Scenario: Geçerli miktarda para çekme
    Given STANDARD türünde, bakiyesi 1000 TL olan aktif bir hesap var
    When hesaptan 300 TL çekilmeye çalışılır
    Then işlem başarılı olmalı
    And hesabın bakiyesi 700 TL olmalı

  Scenario: Bakiyeden fazla para çekme girişimi
    Given STANDARD türünde, bakiyesi 500 TL olan aktif bir hesap var
    When hesaptan 500.01 TL çekilmeye çalışılır
    Then işlem reddedilmiş olmalı
    And hesabın bakiyesi değişmemiş olmalı

  @hata
  Scenario: Bakiyenin tamamını çekme (R-3.4)
    Given STANDARD türünde, bakiyesi 300 TL olan aktif bir hesap var
    When hesaptan 300 TL çekilmeye çalışılır
    Then işlem başarılı olmalı
    And hesabın bakiyesi 0 TL olmalı

  @hata
  Scenario: Dondurulmuş hesaptan para çekme girişimi (R-3.3)
    Given STANDARD türünde, bakiyesi 1000 TL olan aktif bir hesap var
    And hesap dondurulmuş
    When hesaptan 100 TL çekilmeye çalışılır
    Then işlem reddedilmiş olmalı
    And hesabın bakiyesi değişmemiş olmalı

  Scenario Outline: Günlük çekim limiti sınır değerleri
    Given <tur> türünde, bakiyesi <bakiye> TL olan aktif bir hesap var
    When hesaptan <tutar> TL çekilmeye çalışılır
    Then işlem <sonuc> olmalı

    Examples: Limit içinde veya limiti aşan
      | tur      | bakiye | tutar    | sonuc       |
      | STANDARD | 10000  | 5000     | başarılı    |
      | STANDARD | 10000  | 5000.01  | reddedilmiş |
      | PREMIUM  | 30000  | 20000.01 | reddedilmiş |

    @hata
    Examples: PREMIUM tam limit dahil olmalı
      | tur     | bakiye | tutar | sonuc    |
      | PREMIUM | 30000  | 20000 | başarılı |