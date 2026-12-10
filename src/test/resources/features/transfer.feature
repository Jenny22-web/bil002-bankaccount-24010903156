Feature: Hesaplar Arası Transfer
  Müşteri bir hesabından başka bir hesaba para göndermek istiyor.

  Scenario: İki aktif hesap arasında başarılı transfer
    Given STANDARD türünde, bakiyesi 500 TL olan aktif bir hesap var
    And bakiyesi 100 TL olan ikinci bir aktif hesap var
    When hesaptan hedef hesaba 200 TL transfer edilmeye çalışılır
    Then işlem başarılı olmalı
    And hesabın bakiyesi 300 TL olmalı
    And hedef hesabın bakiyesi 300 TL olmalı

  Scenario: Yetersiz bakiye ile transfer girişimi
    Given STANDARD türünde, bakiyesi 100 TL olan aktif bir hesap var
    And bakiyesi 0 TL olan ikinci bir aktif hesap var
    When hesaptan hedef hesaba 100.01 TL transfer edilmeye çalışılır
    Then işlem reddedilmiş olmalı
    And hesabın bakiyesi değişmemiş olmalı
    And hedef hesabın bakiyesi değişmemiş olmalı

  Scenario: Bakiyenin tamamı transfer edilebilir
    Given STANDARD türünde, bakiyesi 100 TL olan aktif bir hesap var
    And bakiyesi 0 TL olan ikinci bir aktif hesap var
    When hesaptan hedef hesaba 100 TL transfer edilmeye çalışılır
    Then işlem başarılı olmalı
    And hesabın bakiyesi 0 TL olmalı
    And hedef hesabın bakiyesi 100 TL olmalı

  Scenario: Gönderen hesap dondurulmuşsa transfer reddedilir
    Given STANDARD türünde, bakiyesi 500 TL olan aktif bir hesap var
    And bakiyesi 100 TL olan ikinci bir aktif hesap var
    And hesap dondurulmuş
    When hesaptan hedef hesaba 200 TL transfer edilmeye çalışılır
    Then işlem reddedilmiş olmalı
    And hesabın bakiyesi değişmemiş olmalı
    And hedef hesabın bakiyesi değişmemiş olmalı

  @hata
  Scenario Outline: Alıcı hesap aktif değilse transfer reddedilir (R-4.3)
    Given STANDARD türünde, bakiyesi 500 TL olan aktif bir hesap var
    And bakiyesi 0 TL olan ikinci bir aktif hesap var
    And hedef hesap <durum>
    When hesaptan hedef hesaba 200 TL transfer edilmeye çalışılır
    Then işlem reddedilmiş olmalı
    And hesabın bakiyesi değişmemiş olmalı

    Examples:
      | durum       |
      | dondurulmuş |
      | kapatılmış  |

  @hata
  Scenario: Aynı hesaba transfer reddedilir (R-4.4)
    Given STANDARD türünde, bakiyesi 500 TL olan aktif bir hesap var
    When hesaptan kendisine 100 TL transfer edilmeye çalışılır
    Then işlem reddedilmiş olmalı