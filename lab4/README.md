# Lab 4 — A message broker

## Structure

```
lab4/
├── core/          # shared: Message, PublishRequest, broker.proto (+ generated gRPC code)
├── broker/        # the broker: HTTP (md.utm.broker.http) and gRPC (md.utm.broker.grpc)
├── publisher/     # console publisher: HTTP and gRPC
├── subscriber/    # console subscriber: HTTP and gRPC
├── topics.txt     # the fixed list of topics, one per line
├── tokens.json    # publisher tokens: token → publisher name + allowed topics
└── prerequisites/ # lab assignment
```

## Requirements to build

- JDK 25 (Maven comes with the wrapper `./mvnw`)

## Build

From this folder (`lab4/`):

```sh
./mvnw clean package
```

Each of `broker/`, `publisher/` and `subscriber/` gets a runnable jar in its `target/` folder, holding both the HTTP and the gRPC programs:
`java -jar` starts the HTTP program, `java -cp … <class>` starts the gRPC one.

## Configuration

The broker reads these from the folder it is started in, so start it from `lab4/`:

| File | Content |
|---|---|
| `topics.txt` | the topics, one per line (`#` starts a comment) |
| `tokens.json` | `{ "<token>": { "publisher": "<name>", "topics": ["<topic>", …] } }` |
| `data/` | created by the broker: the messages of each topic, kept across restarts |

The publisher reads its token from the environment variable `BROKER_TOKEN`, so the token never appears in the command line.
Without it, every publish is rejected (401 / `UNAUTHENTICATED`). The user name given to the publisher must be the token's publisher.

## Run: Part 1 (HTTP, port 8080)

```sh
# Broker
java -jar broker/target/broker-http.jar

# Subscriber: <broker address> <topic>
java -jar subscriber/target/subscriber-http.jar 127.0.0.1:8080 grades

# Publisher: <broker address> <topic> <user name>, token in BROKER_TOKEN
BROKER_TOKEN=t-teacher-7f3a java -jar publisher/target/publisher-http.jar 127.0.0.1:8080 grades teacher
```

Every line typed in the publisher is one message; Ctrl+D ends it. The subscriber shows:

```
[grades] teacher: Lab 3 grades are online
```

## Run: Part 2 (gRPC, port 50051)

```sh
# Broker
java -cp broker/target/broker-http.jar md.utm.broker.grpc.GrpcBrokerMain

# Subscriber: <broker address> <topic>
java -cp subscriber/target/subscriber-http.jar md.utm.subscriber.GrpcSubscriberMain 127.0.0.1:50051 grades

# Publisher: <broker address> <topic> <user name>, token in BROKER_TOKEN
BROKER_TOKEN=t-teacher-7f3a java -cp publisher/target/publisher-http.jar md.utm.publisher.grpc.GrpcPublisherMain 127.0.0.1:50051 grades teacher
```

## Setting the token

`BROKER_TOKEN=… java …` sets it for that one command (bash, zsh, fish). To set it for the whole terminal instead:

```sh
export BROKER_TOKEN=t-teacher-7f3a        # bash, zsh
set -x BROKER_TOKEN t-teacher-7f3a        # fish
$env:BROKER_TOKEN = "t-teacher-7f3a"      # Windows PowerShell
```

The tokens of `tokens.json`:

| Token | Publisher | May publish to |
|---|---|---|
| `t-teacher-7f3a` | `teacher` | `grades`, `news` |
| `t-ana-91c2` | `Ana` | `news` |

## Two computers

Both brokers listen on every network interface. On the other computer, use the broker computer's IP address instead of `127.0.0.1`
(for example `192.168.1.20:8080`), and allow the port in that computer's firewall.
