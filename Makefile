.PHONY: run test lint format seed migrate help

help: ## list the targets
	@grep -E '^[a-z]+:.*##' $(MAKEFILE_LIST) | sed 's/:.*##/ -/'

run: ## start the frontend, the backend and PostgreSQL (docker compose up)
	docker compose up --build

test: ## backend (JUnit on a real PostgreSQL) and frontend tests
	scripts/test.sh

lint: ## spotless, checkstyle, eslint, tsc
	scripts/lint.sh

format: ## spotless (google-java-format) and prettier
	scripts/format.sh

seed: ## create the first administrator in the running app (the password is printed once)
	docker compose exec backend java -jar /app/app.jar --spring.main.web-application-type=none --app.task=seed --logging.level.root=OFF

migrate: ## apply the database migrations in the running app (they also run when it starts)
	docker compose exec backend java -jar /app/app.jar --spring.main.web-application-type=none --app.task=migrate --logging.level.root=OFF
