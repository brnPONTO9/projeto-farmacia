package farmacia.ui;

import javax.swing.table.DefaultTableModel;

/** Tabela somente leitura, com o tipo de cada coluna para ordenar corretamente. */
class ModeloTabela extends DefaultTableModel {

    private static final long serialVersionUID = 1L;

    private final transient Class<?>[] tipos;

    ModeloTabela(String[] colunas, Class<?>... tipos) {
        super(colunas, 0);
        this.tipos = tipos;
    }

    @Override
    public Class<?> getColumnClass(int coluna) {
        return tipos[coluna];
    }

    @Override
    public boolean isCellEditable(int linha, int coluna) {
        return false;
    }
}
