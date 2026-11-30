package farmacia.modelo;

import java.io.Serializable;
import java.time.LocalDate;
import java.time.Period;

public class Cliente implements Serializable {

    private static final long serialVersionUID = 1L;

    private int id;
    private final String nome;
    private final String cpf;
    private final String telefone;
    private final LocalDate nascimento;

    public Cliente(String nome, String cpf, String telefone, LocalDate nascimento) {
        this.nome = nome == null ? "" : nome.trim();
        this.cpf = Cpf.somenteDigitos(cpf);
        this.telefone = telefone == null ? "" : telefone.trim();
        this.nascimento = nascimento;
    }

    public int idadeEm(LocalDate data) {
        return Period.between(nascimento, data).getYears();
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getNome() {
        return nome;
    }

    public String getCpf() {
        return cpf;
    }

    public String getTelefone() {
        return telefone;
    }

    public LocalDate getNascimento() {
        return nascimento;
    }

    @Override
    public String toString() {
        return nome + " (" + Cpf.formatar(cpf) + ")";
    }
}
