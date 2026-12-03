# tenavu-log

Structured logging connector for Mule 4, part of the tenavu family. It follows the
[tenavu contract](https://github.com/tenavu/tenavu-contract/blob/7ea0aac/docs/contract.md).

**Status: not usable from Mule yet.** What exists is the data policy engine in plain Java, which
the log operation and the scope will call. Nothing is published.

## The data policy engine

Package `com.tenavu.log.policy`. It implements contract section 2.

```java
// Load once. A PolicyException must stop the deployment.
DataPolicy policy = DataPolicy.load(applicationClassLoader, name -> lookUpProperty(name));

Masked content = policy.mask(Section.CONTENT, map);       // maps, lists, strings, numbers, booleans, null
Masked payload = policy.maskJson(Section.PAYLOAD, json);  // JSON text, masked by structure
Masked others  = policy.maskAttributes(topLevelValues);   // body, exception.*, user.id, attributes

content.value();  // a new masked copy; numbers are BigDecimal
content.paths();  // for tenavu.masked_fields: paths, never values, at most 50 per call
```

Masking runs in the calling thread, never changes its input, never throws, and is not
idempotent: do not feed an output through it again. What it cannot mask becomes `"[REDACTED]"`.

Configuration, all optional:

| Where | What |
|---|---|
| `tenavu/policy.yaml` on the classpath | the application policy |
| `tenavu/policies/<name>.yaml` | company policies, named in `extends` |
| `tenavu/packs/<name>.yaml` | company packs, named in `packs`; field names only, and the name needs a `-` (`acme-uk`) |
| `tenavu.policy.mode` | `default` or `strict`; anything else stops the load |
| `tenavu.policy.hash_key` | the key of `hash`; without it, values are redacted |

The `uk` pack ships in the jar and cannot be replaced. Only it and the core have patterns: a listed
company pack with a `detectors` key, even an empty one, stops the load.

In YAML flow style, quote a path that has `[]`: `{ path: "content.items[].email", class: personal }`.

## What the floor does not cover

Masking is a best-effort control over known formats and field names, not a guarantee. Read the
contract's list ("What the floor does not cover"). In short, these can pass:

- a secret held as text inside a string (`client_secret=…`, XML, JSON inside a string);
- field names that only contain a floor name (`newPassword`, `authToken`);
- a card number glued to other digits, or split by anything but one space or hyphen;
- data used as an object key (only the floor detectors run on keys);
- free text in `body` and `exception.message` that no detector matches;
- compressed IPv6 addresses;
- a floor name that is not the last part of an attribute key (`app.token.type`);
- a dotted key inside `content` or `payload` (`content.db.password` passes in `default` mode: keys
  there are matched whole).

Also in this engine:

- Two keys of one object that mask to the same text collide: one survives, and which one is not
  defined.
- Only the types above are accepted; anything else, a structure that contains itself or is deeper
  than 256 levels, and a number over 1000 digits become `"[REDACTED]"`. In maps only that value is
  lost; `maskJson` redacts the whole text when a number is over 1000 digits or the nesting is over
  1000 levels (the JSON reader's limits).
- There is no limit on input size and no time budget for the detectors.
- Top-level attribute keys are returned as given; the engine does not validate them.
- A top-level attribute is removed when its key, or the last dot-separated part of it, is a floor
  name (`service.token`). A floor name of several parts under a prefix (`com.acme.api.key`) is not
  caught.
- Only exact envelope keys pass whole (`service.name`, `service.version`, `severity_text`,
  `severity_number` among them): do not put application data in them.

## Build

Java 17 and Maven 3.9.

```bash
mvn clean verify
```

The files copied from `tenavu-contract` (the `uk` pack, schemas, masking and pack vectors) are pinned to
the commit in `src/test/resources/contract/commit`. To check the copies, with a checkout of that
repository:

```bash
scripts/contract-files.sh check ../tenavu-contract
```

## More

- [Architecture](docs/architecture.md)
- [Specifications](openspec/)
