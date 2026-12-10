Feature: Hesap Durumu Yönetimi
  Banka hesabı dondurulabilir, çözülebilir ve kapatılabilir; geçişler kurallara uymalı.

  Scenario: Aktif hesap dondurulur
    Given STANDARD türünde, bakiyesi 100 TL olan aktif bir hesap var
    When hesap dondurulmaya çalışılır
    Then işlem başarılı olmalı
    And hesabın durumu FROZEN olmalı
    And hesabın bakiyesi değişmemiş olmalı

  Scenario: Dondurulmuş hesap tekrar aktif yapılır
    Given STANDARD türünde, bakiyesi 100 TL olan aktif bir hesap var
    And hesap dondurulmuş
    When hesabın dondurması kaldırılmaya çalışılır
    Then işlem başarılı olmalı
    And hesabın durumu ACTIVE olmalı

  Scenario: Bakiyesi sıfır olan hesap kapatılır
    Given STANDARD türünde, bakiyesi 0 TL olan aktif bir hesap var
    When hesap kapatılmaya çalışılır
    Then işlem başarılı olmalı
    And hesabın durumu CLOSED olmalı

  Scenario: Aktif hesabın dondurması kaldırılamaz
    Given STANDARD türünde, bakiyesi 100 TL olan aktif bir hesap var
    When hesabın dondurması kaldırılmaya çalışılır
    Then işlem reddedilmiş olmalı
    And hesabın durumu ACTIVE olmalı

  Scenario Outline: Kapalı hesap üzerinde hiçbir durum değişikliği yapılamaz
    Given STANDARD türünde, bakiyesi 0 TL olan aktif bir hesap var
    And hesap kapatılmış
    When <islem>
    Then işlem reddedilmiş olmalı
    And hesabın durumu CLOSED olmalı

    Examples:
      | islem                                     |
      | hesap dondurulmaya çalışılır              |
      | hesabın dondurması kaldırılmaya çalışılır |
      | hesap kapatılmaya çalışılır               |

  @hata
  Scenario: Dondurulmuş hesap tekrar dondurulamaz (R-5.1)
    Given STANDARD türünde, bakiyesi 100 TL olan aktif bir hesap var
    And hesap dondurulmuş
    When hesap dondurulmaya çalışılır
    Then işlem reddedilmiş olmalı

  @hata
  Scenario: Bakiyesi olan hesap kapatılamaz (R-7.2)
    Given STANDARD türünde, bakiyesi 100 TL olan aktif bir hesap var
    When hesap kapatılmaya çalışılır
    Then işlem reddedilmiş olmalı
    And hesabın durumu ACTIVE olmalı