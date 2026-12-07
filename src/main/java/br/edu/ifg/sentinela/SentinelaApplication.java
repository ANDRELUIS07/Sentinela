package br.edu.ifg.sentinela;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;
/** Ponto de entrada compartilhado pelos perfis coordenador, sentinela e teste.
 * @SpringBootApplication habilita configuração automática e busca de componentes.
 * @EnableScheduling habilita os métodos periódicos anotados com @Scheduled.
 * O perfil ativo seleciona a função do processo sem duplicar o projeto.
 */
@SpringBootApplication
@EnableScheduling
public class SentinelaApplication {
    /** Inicia o contexto Spring usando os argumentos da linha de comando. */
    public static void main(String[] args) {
        SpringApplication.run(SentinelaApplication.class, args);
    }
}
