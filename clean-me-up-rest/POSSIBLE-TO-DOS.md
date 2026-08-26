Improvements to consider
- currently the service is stateless and implies a single instance running in a local infra
- once we add redundancy and balancing we need to improve upon the outlined functionalities for a distributed setup
  - stateful record keeping (DB)
  - separate acceptance and processing
  - introduction of callbacks / status message streaming
  - indempotence/dedup distributed cache (valkey/redis/rabbit) and backpressure
  - rate limiting
- tracking is based on id currently, if we have multiple users we should make the uniqueness more sophisticated - id, tenant-id, user-id etc
- rolling deployments with backward compatibility should make this one prod ready for a bigger scale
- improve error handling based on legacy system feedback
  - retry mechanism with short backoff
- add auth method if public facing 
- secrets need to be passed during deployment from a vauly/secrets-manager so that they are not exposed
- plain text logging should be dropped from the legacy service to prevent accidental info leaks

