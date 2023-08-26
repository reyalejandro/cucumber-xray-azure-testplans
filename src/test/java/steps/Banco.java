package steps;


import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import pages.BancoPage;

public class Banco {

    BancoPage bancoPage = new BancoPage();

    @When("Entro a {string}")
    public void entroA(String menu) {
        bancoPage.IngresarMenu();
        bancoPage.IngresarMenuOpcion("Beneficios");
    }

    @Then("Valido las {string}")
    public void validoLas(String funcionabilidad) {
        bancoPage.verificarFuncionalidad(funcionabilidad);
    }
}
