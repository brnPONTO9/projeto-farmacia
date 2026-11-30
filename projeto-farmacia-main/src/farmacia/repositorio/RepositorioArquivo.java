package farmacia.repositorio;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/** Grava os dados em um único arquivo local, sem precisar de banco de dados. */
public class RepositorioArquivo implements Repositorio {

    private final Path arquivo;

    public RepositorioArquivo(Path arquivo) {
        this.arquivo = arquivo.toAbsolutePath();
    }

    @Override
    public boolean existe() {
        return Files.exists(arquivo);
    }

    @Override
    public Dados carregar() {
        if (!existe()) {
            return new Dados();
        }
        try (ObjectInputStream entrada = new ObjectInputStream(Files.newInputStream(arquivo))) {
            return (Dados) entrada.readObject();
        } catch (IOException | ClassNotFoundException | ClassCastException e) {
            throw new RepositorioException("Não foi possível ler o arquivo de dados:\n" + arquivo, e);
        }
    }

    /**
     * Escreve primeiro em um arquivo temporário e só então substitui o original,
     * para uma falha no meio da gravação não corromper os dados.
     */
    @Override
    public void salvar(Dados dados) {
        Path temporario = arquivo.resolveSibling(arquivo.getFileName() + ".tmp");
        try {
            Files.createDirectories(arquivo.getParent());
            try (ObjectOutputStream saida = new ObjectOutputStream(Files.newOutputStream(temporario))) {
                saida.writeObject(dados);
            }
            substituir(temporario);
        } catch (IOException e) {
            throw new RepositorioException("Não foi possível salvar os dados em:\n" + arquivo, e);
        }
    }

    private void substituir(Path temporario) throws IOException {
        try {
            Files.move(temporario, arquivo,
                    StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (AtomicMoveNotSupportedException e) {
            Files.move(temporario, arquivo, StandardCopyOption.REPLACE_EXISTING);
        }
    }
}
