package cn.cctstudio.qqbotauth;
import cn.cctstudio.qqbotauth.verification.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.net.*;
import java.net.http.*;
import java.nio.file.*;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.*;
import static org.junit.jupiter.api.Assertions.*;
class BotBridgeTest {
    @TempDir Path dir;
    final String key=UUID.randomUUID().toString();
    HttpResponse<String> send(HttpClient client,String command,String arg,String token,String group)throws Exception{
        String body=new com.google.gson.Gson().toJson(Map.of("command",command,"member","m","group",group,"arg",arg,"event",UUID.randomUUID().toString()));
        return client.send(HttpRequest.newBuilder(URI.create("http://127.0.0.1:28478/event"))
            .header("Authorization","Bearer "+token).POST(HttpRequest.BodyPublishers.ofString(body)).build(),HttpResponse.BodyHandlers.ofString());
    }
    public static class MockCore{
        public CompletionStage<String> queryQq(UUID id,String command,String arg){return CompletableFuture.completedFuture("服务正常");}
    }
    @Test void bindQueryLeave()throws Exception{
        try(var exec=Executors.newSingleThreadExecutor();var http=HttpClient.newHttpClient()){
            var repository=new SQLiteBindingRepository(dir.resolve("db"),exec);
            repository.initialize().join();
            var codes=new VerificationService(6,Duration.ofMinutes(5));
            var bindings=new BindingService(repository,codes,ignored->{});
            var code=codes.create(UUID.randomUUID(),"Merlin");
            try(var api=new BotBridge(bindings,Set.of("g"),key,null)){
                var ready=HttpRequest.newBuilder(URI.create("http://127.0.0.1:28478/event/ready")).header("Authorization","Bearer "+key).POST(HttpRequest.BodyPublishers.noBody()).build();
                assertEquals(503,http.send(ready,HttpResponse.BodyHandlers.discarding()).statusCode());
                api.attach(new MockCore());
                assertEquals(204,http.send(ready,HttpResponse.BodyHandlers.discarding()).statusCode());
                assertEquals("服务正常",send(http,"在线","",key,"g").body());
                assertEquals(403,send(http,"绑定",code.value(),"wrong","g").statusCode());
                assertEquals(403,send(http,"绑定",code.value(),key,"other").statusCode());
                assertEquals("绑定成功，游戏账号 Merlin\n绑定奖励已发放。",send(http,"绑定",code.value(),key,"g").body());
                assertTrue(send(http,"查询","",key,"g").body().contains("Merlin"));
                assertEquals("已解除绑定。",send(http,"退群","",key,"g").body());
                assertEquals("未绑定账号。",send(http,"查询","",key,"g").body());
            }
        }
    }
}
