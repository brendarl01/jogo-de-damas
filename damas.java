import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.util.ArrayList;
import java.util.List;

/**
 * Jogo de Damas - Implementação completa em Java com Swing
 * Regras brasileiras: tabuleiro 8x8, peças se movem na diagonal,
 * capturas são obrigatórias, damas podem se mover livremente.
 */
public class Damas extends JFrame {

    // ───────────────────────────── Constantes ─────────────────────────────
    static final int TAMANHO      = 8;
    static final int CELL         = 80;
    static final int VAZIO        = 0;
    static final int PECA_BRANCA  = 1;
    static final int PECA_PRETA   = 2;
    static final int DAMA_BRANCA  = 3;
    static final int DAMA_PRETA   = 4;

    // ───────────────────────────── Estado do jogo ─────────────────────────
    int[][] tabuleiro = new int[TAMANHO][TAMANHO];
    int turno         = PECA_BRANCA;   // brancas começam
    int selLinha      = -1;
    int selColuna     = -1;
    boolean jogoAcabou = false;

    List<int[]> movimentosValidos  = new ArrayList<>();
    List<int[]> capturasPossiveis  = new ArrayList<>();  // capturas globais do turno

    // ───────────────────────────── UI ─────────────────────────────────────
    TabuleiroPanel painelTabuleiro;
    JLabel labelStatus;

    // ======================================================================
    //  Ponto de entrada
    // ======================================================================
    public static void main(String[] args) {
        SwingUtilities.invokeLater(Damas::new);
    }

    // ======================================================================
    //  Construtor
    // ======================================================================
    public Damas() {
        super("Jogo de Damas");
        inicializarTabuleiro();

        painelTabuleiro = new TabuleiroPanel();
        labelStatus = new JLabel("Vez das Brancas", SwingConstants.CENTER);
        labelStatus.setFont(new Font("Segoe UI", Font.BOLD, 16));
        labelStatus.setPreferredSize(new Dimension(TAMANHO * CELL, 40));

        JButton btnNovo = new JButton("Novo Jogo");
        btnNovo.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        btnNovo.addActionListener(e -> novoJogo());

        JPanel rodape = new JPanel();
        rodape.add(labelStatus);
        rodape.add(btnNovo);

        setLayout(new BorderLayout());
        add(painelTabuleiro, BorderLayout.CENTER);
        add(rodape, BorderLayout.SOUTH);

        pack();
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setResizable(false);
        setLocationRelativeTo(null);
        setVisible(true);
    }

    // ======================================================================
    //  Inicialização
    // ======================================================================
    void inicializarTabuleiro() {
        for (int l = 0; l < TAMANHO; l++) {
            for (int c = 0; c < TAMANHO; c++) {
                tabuleiro[l][c] = VAZIO;
            }
        }
        // Peças pretas: linhas 0-2, casas escuras
        for (int l = 0; l < 3; l++) {
            for (int c = 0; c < TAMANHO; c++) {
                if ((l + c) % 2 == 1) tabuleiro[l][c] = PECA_PRETA;
            }
        }
        // Peças brancas: linhas 5-7, casas escuras
        for (int l = 5; l < TAMANHO; l++) {
            for (int c = 0; c < TAMANHO; c++) {
                if ((l + c) % 2 == 1) tabuleiro[l][c] = PECA_BRANCA;
            }
        }
        turno = PECA_BRANCA;
        selLinha = selColuna = -1;
        jogoAcabou = false;
        movimentosValidos.clear();
        capturasPossiveis = todasCapturasPossiveis(turno);
    }

    void novoJogo() {
        inicializarTabuleiro();
        atualizarStatus();
        painelTabuleiro.repaint();
    }

    // ======================================================================
    //  Lógica de movimento
    // ======================================================================

    /** Retorna true se a peça pertence ao jogador do turno atual. */
    boolean ehMinhaPeca(int peca) {
        if (turno == PECA_BRANCA) return peca == PECA_BRANCA || peca == DAMA_BRANCA;
        return peca == PECA_PRETA || peca == DAMA_PRETA;
    }

    boolean ehPecaBranca(int peca) { return peca == PECA_BRANCA || peca == DAMA_BRANCA; }
    boolean ehPecaPreta (int peca) { return peca == PECA_PRETA  || peca == DAMA_PRETA;  }
    boolean ehDama      (int peca) { return peca == DAMA_BRANCA || peca == DAMA_PRETA;  }

    /** Calcula movimentos válidos para a peça em (l,c). */
    List<int[]> movimentosDe(int l, int c) {
        List<int[]> mov = new ArrayList<>();
        int peca = tabuleiro[l][c];
        if (peca == VAZIO) return mov;

        // ─ Capturas ─
        List<int[]> cap = capturasDe(l, c);
        if (!cap.isEmpty()) return cap;

        // Se há capturas disponíveis no tabuleiro, só capturas são permitidas
        if (!capturasPossiveis.isEmpty()) return mov;

        // ─ Movimentos simples ─
        int[] dirs;
        if (ehDama(peca)) {
            dirs = new int[]{-1, 1};   // todas as diagonais
        } else if (ehPecaBranca(peca)) {
            dirs = new int[]{-1};      // brancas sobem
        } else {
            dirs = new int[]{1};       // pretas descem
        }

        if (ehDama(peca)) {
            // Dama: desliza em qualquer distância
            for (int dl : new int[]{-1, 1}) {
                for (int dc : new int[]{-1, 1}) {
                    int nl = l + dl, nc = c + dc;
                    while (nl >= 0 && nl < TAMANHO && nc >= 0 && nc < TAMANHO
                            && tabuleiro[nl][nc] == VAZIO) {
                        mov.add(new int[]{nl, nc});
                        nl += dl; nc += dc;
                    }
                }
            }
        } else {
            for (int dl : dirs) {
                for (int dc : new int[]{-1, 1}) {
                    int nl = l + dl, nc = c + dc;
                    if (dentroDoBotabuleiro(nl, nc) && tabuleiro[nl][nc] == VAZIO) {
                        mov.add(new int[]{nl, nc});
                    }
                }
            }
        }
        return mov;
    }

    /** Calcula capturas possíveis para a peça em (l,c). */
    List<int[]> capturasDe(int l, int c) {
        return capturasDe(l, c, tabuleiro, new ArrayList<>());
    }

    List<int[]> capturasDe(int l, int c, int[][] tab, List<int[]> jaCapturadas) {
        List<int[]> destinos = new ArrayList<>();
        int peca = tab[l][c];
        if (peca == VAZIO) return destinos;

        if (ehDama(peca)) {
            // Dama: captura deslizando
            for (int dl : new int[]{-1, 1}) {
                for (int dc : new int[]{-1, 1}) {
                    // Avança até encontrar uma peça adversária
                    int nl = l + dl, nc = c + dc;
                    while (dentroDoBotabuleiro(nl, nc) && tab[nl][nc] == VAZIO) {
                        nl += dl; nc += dc;
                    }
                    if (!dentroDoBotabuleiro(nl, nc)) continue;
                    int alvo = tab[nl][nc];
                    if (alvo == VAZIO) continue;
                    boolean jaFoi = jaCapturadas.stream().anyMatch(p -> p[0]==nl && p[1]==nc);
                    if (jaFoi) continue;
                    boolean adversario = (ehPecaBranca(peca) && ehPecaPreta(alvo))
                                      || (ehPecaPreta(peca) && ehPecaBranca(alvo));
                    if (!adversario) continue;
                    // Pousa depois da peça capturada
                    int pl = nl + dl, pc2 = nc + dc;
                    while (dentroDoBotabuleiro(pl, pc2) && tab[pl][pc2] == VAZIO) {
                        destinos.add(new int[]{pl, pc2, nl, nc});  // destino + posição capturada
                        pl += dl; pc2 += dc;
                    }
                }
            }
        } else {
            // Peça normal: salta uma casa
            for (int dl : new int[]{-1, 1}) {
                for (int dc : new int[]{-1, 1}) {
                    int ml = l + dl, mc = c + dc;   // meio (peça adversária)
                    int pl = l + 2*dl, pc2 = c + 2*dc; // pouso
                    if (!dentroDoBotabuleiro(pl, pc2)) continue;
                    int alvo = tab[ml][mc];
                    if (alvo == VAZIO) continue;
                    boolean jaFoi = jaCapturadas.stream().anyMatch(p -> p[0]==ml && p[1]==mc);
                    if (jaFoi) continue;
                    boolean adversario = (ehPecaBranca(peca) && ehPecaPreta(alvo))
                                      || (ehPecaPreta(peca) && ehPecaBranca(alvo));
                    if (adversario && tab[pl][pc2] == VAZIO) {
                        destinos.add(new int[]{pl, pc2, ml, mc});
                    }
                }
            }
        }
        return destinos;
    }

    /** Lista todas as capturas possíveis do jogador atual. */
    List<int[]> todasCapturasPossiveis(int jogador) {
        List<int[]> todas = new ArrayList<>();
        for (int l = 0; l < TAMANHO; l++) {
            for (int c = 0; c < TAMANHO; c++) {
                int peca = tabuleiro[l][c];
                if ((jogador == PECA_BRANCA && ehPecaBranca(peca))
                 || (jogador == PECA_PRETA  && ehPecaPreta(peca))) {
                    if (!capturasDe(l, c).isEmpty()) todas.add(new int[]{l, c});
                }
            }
        }
        return todas;
    }

    boolean dentroDoBotabuleiro(int l, int c) {
        return l >= 0 && l < TAMANHO && c >= 0 && c < TAMANHO;
    }

    // ======================================================================
    //  Execução do movimento
    // ======================================================================
    void executarMovimento(int destL, int destC) {
        // Verifica se é captura
        int[] capturado = null;
        for (int[] mv : movimentosValidos) {
            if (mv[0] == destL && mv[1] == destC) {
                if (mv.length == 4) capturado = new int[]{mv[2], mv[3]};
                break;
            }
        }

        // Move a peça
        tabuleiro[destL][destC] = tabuleiro[selLinha][selColuna];
        tabuleiro[selLinha][selColuna] = VAZIO;

        if (capturado != null) {
            tabuleiro[capturado[0]][capturado[1]] = VAZIO;
        }

        // Promoção a dama
        promoverSeNecessario(destL, destC);

        // Verifica multicaptura
        if (capturado != null) {
            List<int[]> proxCapt = capturasDe(destL, destC);
            if (!proxCapt.isEmpty()) {
                // Continua com a mesma peça
                selLinha = destL;
                selColuna = destC;
                movimentosValidos = proxCapt;
                atualizarStatus();
                painelTabuleiro.repaint();
                return;
            }
        }

        // Passa o turno
        turno = (turno == PECA_BRANCA) ? PECA_PRETA : PECA_BRANCA;
        selLinha = selColuna = -1;
        movimentosValidos.clear();
        capturasPossiveis = todasCapturasPossiveis(turno);

        verificarFimDeJogo();
        atualizarStatus();
        painelTabuleiro.repaint();
    }

    void promoverSeNecessario(int l, int c) {
        int peca = tabuleiro[l][c];
        if (peca == PECA_BRANCA && l == 0) tabuleiro[l][c] = DAMA_BRANCA;
        if (peca == PECA_PRETA  && l == TAMANHO - 1) tabuleiro[l][c] = DAMA_PRETA;
    }

    void verificarFimDeJogo() {
        // Sem peças ou sem movimentos = derrota
        boolean temMovimento = false;
        outer:
        for (int l = 0; l < TAMANHO; l++) {
            for (int c = 0; c < TAMANHO; c++) {
                int peca = tabuleiro[l][c];
                if (ehMinhaPeca(peca) && !movimentosDe(l, c).isEmpty()) {
                    temMovimento = true;
                    break outer;
                }
            }
        }
        if (!temMovimento) {
            jogoAcabou = true;
        }
    }

    void atualizarStatus() {
        if (jogoAcabou) {
            String vencedor = (turno == PECA_BRANCA) ? "Pretas" : "Brancas";
            labelStatus.setText("Fim de jogo! " + vencedor + " venceram!");
        } else {
            String vez = (turno == PECA_BRANCA) ? "Brancas" : "Pretas";
            String obrig = capturasPossiveis.isEmpty() ? "" : " — Captura obrigatória!";
            labelStatus.setText("Vez das " + vez + obrig);
        }
    }

    // ======================================================================
    //  Painel do tabuleiro
    // ======================================================================
    class TabuleiroPanel extends JPanel implements MouseListener {

        static final Color COR_CLARA   = new Color(0xF0D9B5);
        static final Color COR_ESCURA  = new Color(0xB58863);
        static final Color COR_SEL     = new Color(0x78C2AD);
        static final Color COR_MOV     = new Color(0xAAD8C4);
        static final Color COR_OBRIG   = new Color(0xFFD700);

        TabuleiroPanel() {
            setPreferredSize(new Dimension(TAMANHO * CELL, TAMANHO * CELL));
            addMouseListener(this);
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g;
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            // Casas
            for (int l = 0; l < TAMANHO; l++) {
                for (int c = 0; c < TAMANHO; c++) {
                    boolean escura = (l + c) % 2 == 1;
                    boolean selecionada = (l == selLinha && c == selColuna);
                    boolean destino = movimentosValidos.stream()
                                        .anyMatch(m -> m[0] == l && m[1] == c);
                    boolean obrigado = capturasPossiveis.stream()
                                        .anyMatch(m -> m[0] == l && m[1] == c);

                    Color fundo;
                    if (selecionada)    fundo = COR_SEL;
                    else if (destino)   fundo = COR_MOV;
                    else if (obrigado && selLinha < 0) fundo = COR_OBRIG;
                    else                fundo = escura ? COR_ESCURA : COR_CLARA;

                    g2.setColor(fundo);
                    g2.fillRect(c * CELL, l * CELL, CELL, CELL);

                    // Bordas suaves
                    g2.setColor(new Color(0, 0, 0, 30));
                    g2.drawRect(c * CELL, l * CELL, CELL, CELL);
                }
            }

            // Peças
            for (int l = 0; l < TAMANHO; l++) {
                for (int c = 0; c < TAMANHO; c++) {
                    int peca = tabuleiro[l][c];
                    if (peca != VAZIO) desenharPeca(g2, l, c, peca);
                }
            }
        }

        void desenharPeca(Graphics2D g2, int l, int c, int peca) {
            int x = c * CELL + 8, y = l * CELL + 8;
            int d = CELL - 16;

            boolean branca = ehPecaBranca(peca);
            boolean dama   = ehDama(peca);

            // Sombra
            g2.setColor(new Color(0, 0, 0, 60));
            g2.fillOval(x + 3, y + 3, d, d);

            // Corpo
            Color corBase = branca ? new Color(0xF5F0E8) : new Color(0x2C2C2C);
            Color corBrilho = branca ? new Color(0xFFFFFF) : new Color(0x505050);

            GradientPaint gp = new GradientPaint(x, y, corBrilho, x + d, y + d, corBase);
            g2.setPaint(gp);
            g2.fillOval(x, y, d, d);

            // Contorno
            g2.setStroke(new BasicStroke(2));
            g2.setColor(branca ? new Color(0xCCBB99) : new Color(0x111111));
            g2.drawOval(x, y, d, d);

            // Coroa da dama
            if (dama) {
                g2.setColor(new Color(0xFFD700));
                g2.setFont(new Font("Serif", Font.BOLD, 20));
                FontMetrics fm = g2.getFontMetrics();
                String estrela = "★";
                int tx = x + (d - fm.stringWidth(estrela)) / 2;
                int ty = y + (d + fm.getAscent() - fm.getDescent()) / 2;
                g2.drawString(estrela, tx, ty);
            }
        }

        // ── Eventos de clique ──────────────────────────────────────────────
        @Override
        public void mouseClicked(MouseEvent e) {
            if (jogoAcabou) return;

            int c = e.getX() / CELL;
            int l = e.getY() / CELL;
            if (!dentroDoBotabuleiro(l, c)) return;

            int peca = tabuleiro[l][c];

            if (selLinha < 0) {
                // Nenhuma peça selecionada: tenta selecionar
                if (ehMinhaPeca(peca)) {
                    // Se há capturas obrigatórias, só permite selecionar quem pode capturar
                    if (!capturasPossiveis.isEmpty()) {
                        boolean podeCapturar = capturasPossiveis.stream()
                                .anyMatch(p -> p[0] == l && p[1] == c);
                        if (!podeCapturar) return;
                    }
                    selLinha = l;
                    selColuna = c;
                    movimentosValidos = movimentosDe(l, c);
                    repaint();
                }
            } else {
                // Peça já selecionada
                boolean ehDestino = movimentosValidos.stream()
                        .anyMatch(m -> m[0] == l && m[1] == c);

                if (ehDestino) {
                    executarMovimento(l, c);
                } else if (ehMinhaPeca(peca) && !(l == selLinha && c == selColuna)) {
                    // Troca de seleção
                    if (!capturasPossiveis.isEmpty()) {
                        boolean podeCapturar = capturasPossiveis.stream()
                                .anyMatch(p -> p[0] == l && p[1] == c);
                        if (!podeCapturar) return;
                    }
                    selLinha = l;
                    selColuna = c;
                    movimentosValidos = movimentosDe(l, c);
                    repaint();
                } else {
                    // Clicou em casa inválida: deseleciona
                    selLinha = selColuna = -1;
                    movimentosValidos.clear();
                    repaint();
                }
            }
        }

        @Override public void mousePressed(MouseEvent e)  {}
        @Override public void mouseReleased(MouseEvent e) {}
        @Override public void mouseEntered(MouseEvent e)  {}
        @Override public void mouseExited(MouseEvent e)   {}
    }
}