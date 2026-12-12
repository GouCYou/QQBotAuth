package cn.cctstudio.qqbotauth;

import cn.cctstudio.qqbotauth.verification.BindingService;
import com.google.gson.Gson;
import com.sun.net.httpserver.*;
import java.io.*;
import java.net.*;
import java.security.MessageDigest;
import java.util.*;
import java.util.concurrent.*;
import static java.nio.charset.StandardCharsets.UTF_8;

final class BotBridge implements AutoCloseable {
    record Request(String command,String group,String member,String arg,String event){}
    final HttpServer server;
    final Set<String> groups;
    final byte[] authorization;
    final BindingService bindings;
    private record Link(Object service,java.lang.reflect.Method query){}
    private volatile Link link;
    void attach(Object service){
        if(service==null)return;
        try{link=new Link(service,service.getClass().getMethod("queryQq",UUID.class,String.class,String.class));}
        catch(NoSuchMethodException ignored){link=null;}
    }
    final ExecutorService executor=Executors.newFixedThreadPool(4);
    BotBridge(BindingService bindings,Set<String> groups,String key,Object service)throws IOException{
        if(key.length()<32||groups.isEmpty())throw new IllegalStateException("Bridge key and allowed groups required");
        this.groups=groups;this.bindings=bindings;
        authorization=("Bearer "+key).getBytes(UTF_8);attach(service);
        server=HttpServer.create(new InetSocketAddress("127.0.0.1",28478),16);
        server.setExecutor(executor);server.createContext("/event",this::handle);server.start();
    }
    void handle(HttpExchange exchange)throws IOException{
        try(exchange){
            String auth=exchange.getRequestHeaders().getFirst("Authorization");
            if(!exchange.getRequestMethod().equals("POST")||auth==null||!MessageDigest.isEqual(authorization,auth.getBytes(UTF_8))){
                exchange.sendResponseHeaders(403,-1);return;
            }
            if(exchange.getRequestURI().getPath().equals("/event/ready")){
                exchange.sendResponseHeaders(link!=null?204:503,-1);return;
            }
            if(!exchange.getRequestURI().getPath().equals("/event")){exchange.sendResponseHeaders(404,-1);return;}
            String response;
            try{
                byte[] body=exchange.getRequestBody().readNBytes(4097);
                if(body.length>4096){exchange.sendResponseHeaders(413,-1);return;}
                Request r=new Gson().fromJson(new String(body,UTF_8),Request.class);
                if(!groups.contains(r.group)||r.member.isBlank()){exchange.sendResponseHeaders(403,-1);return;}
                response=process(r);
            }catch(Exception e){exchange.sendResponseHeaders(503,-1);return;}
            byte[] bytes=response.getBytes(UTF_8);
            exchange.sendResponseHeaders(200,bytes.length);exchange.getResponseBody().write(bytes);
        }
    }
    String process(Request r)throws Exception{
        return switch(r.command){
            case "绑定" -> {
                var result=bindings.bind(r.arg,r.group,r.member).get(6,TimeUnit.SECONDS);
                yield switch(result.status()){
                    case SUCCESS -> {
                        String name=result.binding()==null?"":result.binding().minecraftName();
                        yield name.isBlank()
                                ? "绑定成功，奖励已发放。"
                                : "绑定成功，游戏账号 "+name+"\n绑定奖励已发放。";
                    }
                    case QQ_ALREADY_BOUND,MINECRAFT_ALREADY_BOUND -> "账号已有绑定，请先查询。";
                    default -> "验证码无效或已过期。";
                };
            }
            case "解绑","退群" -> bindings.unbind(r.group,r.member).get(6,TimeUnit.SECONDS)?"已解除绑定。":"未绑定账号。";
            default -> {
                var result=bindings.findByQq(r.group,r.member).get(4,TimeUnit.SECONDS);
                if(r.command.equals("查询"))yield result.map(b->"已绑定 "+b.minecraftName()).orElse("未绑定账号。");
                Link current=link;
                if(current==null)yield "游戏服务暂不可用。";
                UUID id=result.map(b->b.minecraftUuid()).orElse(null);
                var stage=(CompletionStage<?>)current.query.invoke(current.service,id,r.command,r.arg);
                yield (String)stage.toCompletableFuture().get(6,TimeUnit.SECONDS);
            }
        };
    }
    public void close(){server.stop(0);executor.shutdownNow();}
}
