Feature: Busqueda de google, se esperar realizar e ingresar a una pagina utilizando el buscador de google.


  Background:
  Given Ingresar a google

  @TC:3 @Google @Smoketest @Regresion 
  Scenario: Busqueda google
    When introduzco la palabra "Tsoft"
    And selecciono el resultado de la busqueda "Tsoft"
    Then se visualiza la pagina "https://www.tsoftglobal.com/en/home-english/"

  @TC:5 @Google
  Scenario Outline: Busqueda google parametrizada
    When introduzco la palabra "<Busqueda>"
    And selecciono el resultado de la busqueda "<Busqueda>"
    Then se visualiza la pagina "<Url>"

    Examples:
      | Busqueda | Url                                        |
      | Tsoft    | https://www.tsoftglobal.com/               |
      | Security      | https://personas.bancosecurity.cl/ |