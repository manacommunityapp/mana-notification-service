function fn() {
  return {
    baseUrl: karate.properties['karate.baseUrl'] || 'http://localhost:8080',
    internalKey: karate.properties['karate.internalKey'] || ''
  };
}
