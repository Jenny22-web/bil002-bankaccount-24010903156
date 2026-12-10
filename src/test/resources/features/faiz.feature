Feature: Aylık Faiz Hesaplama
  Aktif hesaplara aylık faiz uygulanır; faiz kuruşa yuvarlanır (R-8.3).

  Scenario Outline: Aylık faiz bakiyeye eklenir
    Given <tur> türünde, bakiyesi <bakiye> TL olan aktif bir hesap var
    When hesaba aylık faiz uygulanmaya çalışılır
    Then işlem başarılı olmalı
    And hesabın bakiyesi <yeniBakiye> TL olmalı

    Examples: Doğru sonuç veren örnekler
      | tur      | bakiye | yeniBakiye |
      | STANDARD | 12000  | 12030      |
      | STANDARD | 0      | 0          |

    @hata
    Examples: Gereksinimlerdeki örnekler (kuruş kaybı)
      | tur      | bakiye  | yeniBakiye |
      | STANDARD | 1000    | 1002.50    |
      | PREMIUM  | 1000    | 1004.17    |
      | PREMIUM  | 2500.50 | 2510.92    |

  Scenario: Dondurulmuş hesaba faiz uygulanmaz
    Given STANDARD türünde, bakiyesi 1000 TL olan aktif bir hesap var
    And hesap dondurulmuş
    When hesaba aylık faiz uygulanmaya çalışılır
    Then işlem reddedilmiş olmalı
    And hesabın bakiyesi değişmemiş olmalı