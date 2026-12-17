CREATE KEYSPACE IF NOT EXISTS supporthub
  WITH replication = {'class': 'SimpleStrategy', 'replication_factor': 1};
